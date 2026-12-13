package hu.partygames.core.net

import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock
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
private const val PINGS = 5

/** A sleeping cloud server needs about a minute to wake up. */
private const val WAKE_MILLIS = 100_000L

data class ClientState(
    val online: Boolean = false,
    /** True while a connection is wanted, even if it is not there at the moment. */
    val connecting: Boolean = false,
    val welcome: ServerMessage.Welcome? = null,
    val room: ServerMessage.Room? = null,
    val error: NetError? = null,
    /** The server could not be reached at all. */
    val unreachable: Boolean = false,
    /** A server on the internet did not answer at once; it is probably still starting. */
    val waking: Boolean = false,
    /** Add this to the device's time to get the server's time. */
    val clockOffset: Long = 0,
    /** Round trip of the measurement behind [clockOffset]; the shorter, the more exact. */
    val roundTrip: Long = Long.MAX_VALUE,
)

fun deviceNow(): Long = Clock.System.now().toEpochMilliseconds()

/** The server's time on this device's clock. */
fun ClientState.serverNow(): Long = deviceNow() + clockOffset

/**
 * "192.168.1.5" and "192.168.1.5:9000" are a computer at home; a name like "games.example.org" is a server
 * on the internet, which is reached encrypted. Full ws, wss, http and https addresses work too.
 */
fun serverUrl(address: String): String {
    val typed = address.trim().trimEnd('/')
    if ("://" in typed) return typed.replaceFirst("http", "ws") + "/ws"
    val internet = ':' !in typed && '.' in typed && !typed.endsWith(".local") && typed.any { it.isLetter() }
    return when {
        internet -> "wss://$typed/ws"
        ':' in typed -> "ws://$typed/ws"
        else -> "ws://$typed:$DEFAULT_PORT/ws"
    }
}

/** The web page that puts a phone straight into the room; this is what the QR code holds. */
fun joinLink(address: String, code: String): String =
    "http" + serverUrl(address).removePrefix("ws").removeSuffix("/ws") + "/?room=$code"

/** The server address and room code of a [joinLink]; null if [link] is something else. */
fun parseJoinLink(link: String): Pair<String, String>? {
    val match = Regex("""^(https?)://([A-Za-z0-9.\-\[\]:]+)/\?room=([A-Za-z0-9]{4})$""").find(link.trim())
        ?: return null
    val (scheme, host, code) = match.destructured
    // A plain "host:port" is what people type; anything else needs its scheme kept.
    val address = if (scheme == "http" && ':' in host) host else "${scheme.replace("http", "ws")}://$host"
    return address to code.uppercase()
}

/** Keeps one device in one room, and gets it back there when the connection drops. */
class RoomClient(private val scope: CoroutineScope, client: HttpClient = HttpClient()) {
    private val http = client.config { install(WebSockets) }
    private val _state = MutableStateFlow(ClientState())
    val state: StateFlow<ClientState> = _state.asStateFlow()

    private var outbox = Channel<ClientMessage>(Channel.BUFFERED)
    private var job: Job? = null
    private val photos = PhotoCache()

    fun connect(address: String, first: ClientMessage) {
        disconnect()
        outbox = Channel(Channel.BUFFERED)
        _state.value = ClientState(connecting = true)
        val url = serverUrl(address)
        val giveUp = deviceNow() + if (url.startsWith("wss")) WAKE_MILLIS else 0
        job = scope.launch {
            var opening = first
            while (true) {
                try {
                    http.webSocket(url) { converse(opening) }
                } catch (e: CancellationException) {
                    throw e
                } catch (
                    // Every network failure ends the same way: show "offline" and try again.
                    @Suppress("TooGenericExceptionCaught", "SwallowedException") e: Exception,
                ) {
                    _state.update { it.copy(online = false) }
                }
                _state.update { it.copy(online = false) }
                val welcome = _state.value.welcome
                if (welcome != null) {
                    opening = ClientMessage.Rejoin(welcome.code, welcome.token)
                } else if (_state.value.error == null && deviceNow() < giveUp) {
                    _state.update { it.copy(waking = true) }
                } else {
                    // Without a seat there is nothing to return to.
                    break
                }
                delay(RETRY_MILLIS)
            }
            _state.update { it.copy(connecting = false, unreachable = it.error == null) }
        }
    }

    private suspend fun DefaultClientWebSocketSession.converse(opening: ClientMessage) {
        transmit(opening)
        repeat(PINGS) { transmit(ClientMessage.Ping(deviceNow())) }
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
        send(Frame.Text(NetJson.encodeToString(ClientMessage.serializer(), keeping(message))))
    }

    private fun keeping(message: ClientMessage): ClientMessage = when (message) {
        is ClientMessage.Create -> message.copy(keepsPhotos = true)
        is ClientMessage.Join -> message.copy(keepsPhotos = true)
        is ClientMessage.Rejoin -> message.copy(keepsPhotos = true)
        else -> message
    }

    private fun handle(message: ServerMessage) {
        // A new seat on the server starts with nothing sent.
        if (message is ServerMessage.Welcome) photos.forget()
        _state.update {
            when (message) {
                is ServerMessage.Welcome -> it.copy(online = true, welcome = message, error = null, waking = false)

                is ServerMessage.Room -> it.copy(online = true, room = photos.restore(message), error = null)

                // A vanished room cannot be rejoined.
                is ServerMessage.Pong -> it.synchronised(message, deviceNow())

                is ServerMessage.Failed -> if (message.reason == NetError.NO_SUCH_ROOM) {
                    ClientState(error = message.reason)
                } else {
                    it.copy(error = message.reason)
                }
            }
        }
        if (message is ServerMessage.Failed && _state.value.welcome == null) job?.cancel()
    }

    /** Keeps the fastest measurement: assume the server answered half way through the round trip. */
    private fun ClientState.synchronised(pong: ServerMessage.Pong, now: Long): ClientState {
        val trip = now - pong.sent
        return if (trip >=
            roundTrip
        ) {
            this
        } else {
            copy(clockOffset = pong.server - (pong.sent + trip / 2), roundTrip = trip)
        }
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
