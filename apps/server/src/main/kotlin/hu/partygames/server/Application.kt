package hu.partygames.server

import hu.partygames.core.content.Decks
import hu.partygames.core.net.ClientMessage
import hu.partygames.core.net.NetJson
import hu.partygames.core.net.ServerMessage
import hu.partygames.games.online.onlineGames
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.http.content.staticFiles
import io.ktor.server.plugins.compression.Compression
import io.ktor.server.response.respondFile
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.websocket.DefaultWebSocketServerSession
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.pingPeriod
import io.ktor.server.websocket.timeout
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import java.io.File
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException

private const val MAX_FRAME = 4096L * 2
private const val BACKLOG = 64

internal fun bundledDeck(name: String) = Decks.parse(
    requireNotNull(Hub::class.java.getResource("/decks/$name.json")) { "Missing deck: $name" }.readText(),
)

/** @param web folder of the built browser client; without it only the app can join. */
fun Application.partyServer(hub: Hub = Hub(onlineGames(::bundledDeck)), web: File? = null) {
    // The browser client is about 13 MB; compressed it is a third of that.
    install(Compression)
    install(WebSockets) {
        pingPeriod = 15.seconds
        timeout = 30.seconds
        maxFrameSize = MAX_FRAME
    }
    routing {
        get("/health") { call.respondText("ok") }
        webSocket("/ws") { serve(hub) }
        if (web != null && web.resolve("index.html").isFile) {
            get("/tv") { call.respondFile(web.resolve("index.html")) }
            staticFiles("/", web)
        }
    }
}

private suspend fun DefaultWebSocketServerSession.serve(hub: Hub) {
    val outbox = Channel<ServerMessage>(BACKLOG)
    val writer = launch {
        for (message in outbox) send(Frame.Text(NetJson.encodeToString(ServerMessage.serializer(), message)))
    }
    val connection = hub.connect { outbox.trySend(it) }
    try {
        for (frame in incoming) {
            if (frame is Frame.Text) {
                val message = decode(frame.readText()) ?: break
                connection.receive(message)
            }
        }
    } finally {
        connection.close()
        writer.cancel()
    }
}

/** Null for anything that is not a message of ours; such a client is disconnected. */
private fun decode(text: String): ClientMessage? = try {
    NetJson.decodeFromString(ClientMessage.serializer(), text)
} catch (@Suppress("SwallowedException") e: SerializationException) {
    null
}
