package hu.partygames.server

import hu.partygames.core.content.Card
import hu.partygames.core.content.fresh
import hu.partygames.core.content.withOwn
import hu.partygames.core.content.without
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

/** The hub with every game, able to mix a host's own cards into the decks and to bring unseen ones. */
fun partyHub(deck: (String) -> List<Card>) = Hub(onlineGames(deck)) { id, cards ->
    OnlineCatalog.firstOrNull { it.id == id }?.create { name ->
        val all = deck(name).withOwn(name, cards.packs).without(cards.bad)
        cards.loaded.addAll(all)
        // The spy guesses from the list of every place, so that deck stays whole.
        if (id == "spy") all else all.fresh(cards.seen, cards.profile)
    }
}

/**
 * @param web folder of the built browser client; without it only the app can join.
 * @param proxied whether a hosting provider's proxy sits in front and tells who the client is.
 * @param deckFile the current deck files, for installed apps to refresh theirs; null if there is none.
 */
fun Application.partyServer(
    hub: Hub,
    web: File? = null,
    proxied: Boolean = false,
    deckFile: (String) -> ByteArray? = { null },
) {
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
        appLinks()
        deckFiles(deckFile)
        webSocket("/ws") {
            val forwarded = call.request.headers["X-Forwarded-For"]?.substringBefore(',')?.trim()
            serve(hub, forwarded?.takeIf { proxied } ?: call.request.local.remoteAddress)
        }
        if (web != null && web.resolve("index.html").isFile) {
            get("/tv") { call.respondFile(web.resolve("index.html")) }
            get("/share") { call.respondFile(web.resolve("index.html")) }
            staticFiles("/", web) {
                // The container image carries compressed copies, so a small machine need not compress.
                preCompressed(CompressedFileType.BROTLI, CompressedFileType.GZIP)
                cacheControl { listOf(caching(it.name)) }
            }
        }
    }
}

// The certificate the released app is signed with; its fingerprint is public, the key is not in the repository.
private const val APP_CERTIFICATE =
    "11:44:32:48:56:9B:F7:DD:0B:1B:B3:DD:13:10:1E:9B:6F:9B:B9:3D:C5:0A:32:00:32:29:3B:A3:30:AE:2B:1F"

private val AssetLinks = """
    [{"relation": ["delegate_permission/common.handle_all_urls"],
      "target": {"namespace": "android_app", "package_name": "hu.partygames.app",
                 "sha256_cert_fingerprints": ["$APP_CERTIFICATE"]}}]
""".trimIndent()

/** Tells Android that the installed app may open the shared links of this server itself. */
private fun Route.appLinks() {
    get("/.well-known/assetlinks.json") { call.respondText(AssetLinks, ContentType.Application.Json) }
}

private val DeckFile = Regex("[a-z0-9-]+\\.json")

/** The current decks, for installed apps to refresh theirs. "v1" is the format of the cards. */
private fun Route.deckFiles(deckFile: (String) -> ByteArray?) {
    get("/decks/v1/{file}") {
        val file = call.parameters["file"].orEmpty()
        val deck = file.takeIf(DeckFile::matches)?.let(deckFile)
        if (deck == null) {
            call.respond(HttpStatusCode.NotFound)
        } else {
            call.respondBytes(deck, ContentType.Application.Json)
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
    val connection = hub.connect(client) { outbox.trySend(it).isSuccess }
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
