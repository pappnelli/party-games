package hu.partygames.core.model

import kotlin.io.encoding.Base64
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One thing handed to another group: a pack of cards or a set of house rules. */
@Serializable
data class Shared(val pack: OwnPack? = null, val rules: RuleBundle? = null)

private const val WHOLE = "PG1"
private const val PIECE = "PGM"

/** Small enough to be read off a phone screen. */
private const val CHUNK = 700
private const val MAX_PIECES = 60

/**
 * Turns a [Shared] into text that fits into QR codes: plain ASCII, one code if it is short, several
 * numbered ones otherwise.
 */
object ShareCode {
    private const val LINK_MARK = "#share="

    /** The page shared links point at: installed apps claim this path only, so a room's link stays in the browser. */
    const val LINK_PATH = "/share"
    private const val APP_MARK = "partygames://share/"

    /** Longer links get cut in some chat apps. */
    const val LONGEST_LINK = 20_000

    fun appLink(code: String): String = APP_MARK + fromLink(code)

    private val json = Json { ignoreUnknownKeys = true }
    private val base64 = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)

    fun text(shared: Shared): String =
        "$WHOLE." + base64.encode(json.encodeToString(Shared.serializer(), shared).encodeToByteArray())

    /** A link that opens the web app with the share; what follows '#' is never sent to the server. */
    fun link(shared: Shared, server: String): String = "https://$server$LINK_PATH$LINK_MARK" + text(shared)

    /** The code inside a link of the web or of the app; any other text as it is. */
    fun fromLink(text: String): String = text.trim().substringAfter(LINK_MARK).substringAfter(APP_MARK)

    fun codes(shared: Shared): List<String> {
        val whole = text(shared)
        if (whole.length <= CHUNK) return listOf(whole)
        val chunks = whole.chunked(CHUNK)
        // Tells the pieces of different things apart.
        val id = whole.hashCode().toUInt().toString(radix = 36)
        return chunks.mapIndexed { index, chunk -> "$PIECE.$id.${index + 1}.${chunks.size}.$chunk" }
    }

    /** Null if the text is not a whole, undamaged share. */
    fun read(text: String): Shared? {
        val body = text.filterNot { it.isWhitespace() }.removePrefix("$WHOLE.")
        return try {
            val shared = json.decodeFromString(Shared.serializer(), base64.decode(body).decodeToString())
            shared.takeIf { it.pack != null || it.rules != null }
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    internal fun piece(text: String): Piece? {
        val parts = text.trim().split('.', limit = 5)
        val number = parts.getOrNull(2)?.toIntOrNull()
        val of = parts.getOrNull(3)?.toIntOrNull()
        val valid = parts.size == 5 && parts[0] == PIECE && of != null && number != null
        return if (valid && of!! in 1..MAX_PIECES && number!! in 1..of) Piece(parts[1], number, of, parts[4]) else null
    }

    internal data class Piece(val id: String, val number: Int, val of: Int, val body: String)
}

sealed interface Scanned {
    data class Done(val shared: Shared) : Scanned

    /** A piece of a longer share; [have] of [of] are in. */
    data class More(val have: Int, val of: Int) : Scanned

    data object Unknown : Scanned
}

/** Puts scanned or pasted codes together, in any order. */
class ShareCollector {
    private var id = ""
    private val pieces = mutableMapOf<Int, String>()

    fun add(input: String): Scanned {
        val text = ShareCode.fromLink(input)
        val piece = ShareCode.piece(text)
        if (piece == null) return ShareCode.read(text)?.let { Scanned.Done(it) } ?: Scanned.Unknown
        if (piece.id != id) {
            pieces.clear()
            id = piece.id
        }
        pieces[piece.number] = piece.body
        return if (pieces.size < piece.of) Scanned.More(pieces.size, piece.of) else whole(piece.of)
    }

    private fun whole(of: Int): Scanned {
        val text = (1..of).joinToString("") { pieces[it].orEmpty() }
        pieces.clear()
        return ShareCode.read(text)?.let { Scanned.Done(it) } ?: Scanned.Unknown
    }
}
