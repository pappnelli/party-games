package hu.partygames.server

import hu.partygames.core.content.Decks
import hu.partygames.core.content.withOwn
import hu.partygames.core.net.ClientMessage
import hu.partygames.core.net.NetJson
import hu.partygames.core.net.ServerMessage
import hu.partygames.games.online.OnlineCatalog
import hu.partygames.games.online.onlineGames
import io.ktor.http.CacheControl
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCallPipeline
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.http.content.CompressedFileType
import io.ktor.server.http.content.staticFiles
import io.ktor.server.plugins.compression.Compression
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.response.respondFile
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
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

// Starting a game may carry the host's own cards.
private const val MAX_FRAME = 512L * 1024
private const val BACKLOG = 64
private const val YEAR_SECONDS = 365 * 24 * 60 * 60

internal fun bundledDeck(name: String) = Decks.parse(
    requireNotNull(Hub::class.java.getResource("/decks/$name.json")) { "Missing deck: $name" }.readText(),
)

/** The hub with every game, able to mix a host's own cards into the bundled decks. */
internal fun partyHub() = Hub(onlineGames(::bundledDeck)) { id, packs ->
    OnlineCatalog.firstOrNull { it.id == id }?.create { name -> bundledDeck(name).withOwn(name, packs) }
}

/**
 * @param web folder of the built browser client; without it only the app can join.
 * @param proxied whether a hosting provider's proxy sits in front and tells who the client is.
 */

fun Application.partyServer(hub: Hub = partyHub(), web: File? = null, proxied: Boolean = false) {
    intercept(ApplicationCallPipeline.Plugins) {
        call.response.headers.append("X-Content-Type-Options", "nosniff")
        call.response.headers.append("X-Frame-Options", "DENY")
        call.response.headers.append("Referrer-Policy", "no-referrer")
    }
    // The browser client is about 13 MB; compressed it is a third of that.
    install(Compression)
    install(WebSockets) {
        pingPeriod = 15.seconds
        timeout = 30.seconds
        maxFrameSize = MAX_FRAME
    }
    routing {
        get("/health") { call.respondText("ok") }
        deckFiles()
        webSocket("/ws") {
            val forwarded = call.request.headers["X-Forwarded-For"]?.substringBefore(',')?.trim()
            serve(hub, forwarded?.takeIf { proxied } ?: call.request.local.remoteAddress)
        }
        if (web != null && web.resolve("index.html").isFile) {
            get("/tv") { call.respondFile(web.resolve("index.html")) }
            staticFiles("/", web) {
                // The container image carries compressed copies, so a small machine need not compress.
                preCompressed(CompressedFileType.BROTLI, CompressedFileType.GZIP)
                cacheControl { listOf(caching(it.name)) }
            }
        }
    }
}

private val DeckFile = Regex("[a-z0-9-]+\\.json")

/** The current decks, for installed apps to refresh theirs. "v1" is the format of the cards. */
private fun Route.deckFiles() {
    get("/decks/v1/{file}") {
        val file = call.parameters["file"].orEmpty()
        val deck = file.takeIf(DeckFile::matches)?.let { Hub::class.java.getResource("/decks/$it") }
        if (deck == null) {
            call.respond(HttpStatusCode.NotFound)
        } else {
            call.respondBytes(deck.readBytes(), ContentType.Application.Json)
        }
    }
}

/** The big files are named after their content, so a browser may keep them for good. */
private fun caching(file: String): CacheControl = if (HashedName.containsMatchIn(file)) {
    CacheControl.MaxAge(maxAgeSeconds = YEAR_SECONDS)
} else {
    CacheControl.NoCache(null)
}

private val HashedName = Regex("^[0-9a-f]{16,}\\.wasm")

private suspend fun DefaultWebSocketServerSession.serve(hub: Hub, client: String) {
    val outbox = Channel<ServerMessage>(BACKLOG)
    val writer = launch {
        for (message in outbox) send(Frame.Text(NetJson.encodeToString(ServerMessage.serializer(), message)))
    }
    val connection = hub.connect(client) { outbox.trySend(it) }
    val budget = MessageBudget()
    try {
        for (frame in incoming) {
            if (frame is Frame.Text) {
                val message = decode(frame.readText()).takeIf { budget.spend() } ?: break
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
