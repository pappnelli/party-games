package hu.partygames.core.net

import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val RETRY_MILLIS = 2000L

data class ClientState(
    val online: Boolean = false,
    /** True while a connection is wanted, even if it is not there at the moment. */
    val connecting: Boolean = false,
    val welcome: ServerMessage.Welcome? = null,
    val room: ServerMessage.Room? = null,
    val error: NetError? = null,
    /** The server could not be reached at all. */
    val unreachable: Boolean = false,
)

/** "192.168.1.5", "192.168.1.5:9000" or a full ws/wss address. */
fun serverUrl(address: String): String {
    val typed = address.trim().trimEnd('/')
    if ("://" in typed) return "$typed/ws"
    val withPort = if (':' in typed) typed else "$typed:$DEFAULT_PORT"
    return "ws://$withPort/ws"
}

/** The web page that puts a phone straight into the room; this is what the QR code holds. */
fun joinLink(address: String, code: String): String =
    "http" + serverUrl(address).removePrefix("ws").removeSuffix("/ws") + "/?room=$code"

/** Keeps one device in one room, and gets it back there when the connection drops. */
class RoomClient(private val scope: CoroutineScope, client: HttpClient = HttpClient()) {
    private val http = client.config { install(WebSockets) }
    private val _state = MutableStateFlow(ClientState())
    val state: StateFlow<ClientState> = _state.asStateFlow()

    private var outbox = Channel<ClientMessage>(Channel.BUFFERED)
    private var job: Job? = null

    fun connect(address: String, first: ClientMessage) {
        disconnect()
        outbox = Channel(Channel.BUFFERED)
        _state.value = ClientState(connecting = true)
        job = scope.launch {
            var opening = first
            while (true) {
                try {
                    http.webSocket(serverUrl(address)) { converse(opening) }
                } catch (e: CancellationException) {
                    throw e
                } catch (
                    // Every network failure ends the same way: show "offline" and try again.
                    @Suppress("TooGenericExceptionCaught", "SwallowedException") e: Exception,
                ) {
                    _state.update { it.copy(online = false) }
                }
                _state.update { it.copy(online = false) }
                // Without a seat there is nothing to return to.
                val welcome = _state.value.welcome ?: break
                opening = ClientMessage.Rejoin(welcome.code, welcome.token)
                delay(RETRY_MILLIS)
            }
            _state.update { it.copy(connecting = false, unreachable = it.error == null) }
        }
    }

    private suspend fun DefaultClientWebSocketSession.converse(opening: ClientMessage) {
        transmit(opening)
        val writer = launch { for (message in outbox) transmit(message) }
        try {
            for (frame in incoming) {
                if (frame is Frame.Text) handle(NetJson.decodeFromString(ServerMessage.serializer(), frame.readText()))
            }
        } finally {
            writer.cancel()
        }
    }

    private suspend fun DefaultClientWebSocketSession.transmit(message: ClientMessage) {
        send(Frame.Text(NetJson.encodeToString(ClientMessage.serializer(), message)))
    }

    private fun handle(message: ServerMessage) {
        _state.update {
            when (message) {
                is ServerMessage.Welcome -> it.copy(online = true, welcome = message, error = null)

                is ServerMessage.Room -> it.copy(online = true, room = message, error = null)

                // A vanished room cannot be rejoined.
                is ServerMessage.Failed -> if (message.reason == NetError.NO_SUCH_ROOM) {
                    ClientState(error = message.reason)
                } else {
                    it.copy(error = message.reason)
                }
            }
        }
        if (message is ServerMessage.Failed && _state.value.welcome == null) job?.cancel()
    }

    fun send(message: ClientMessage) {
        outbox.trySend(message)
    }

    fun disconnect() {
        job?.cancel()
        job = null
        _state.value = ClientState()
    }
}
