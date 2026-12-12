package hu.partygames.app

import hu.partygames.core.content.Card
import hu.partygames.core.content.Decks
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

/**
 * The decks in the app, replaced by newer ones from the server. Anything that goes wrong leaves the
 * deck as it was, so the app plays the same without a network.
 *
 * @param cache where the newer decks are kept; a new install of the app starts with an empty one.
 * @param bundled a file of the decks folder inside the app.
 * @param fetch a file of the server's decks folder, or null if it cannot be had.
 */
internal class DeckUpdates(
    private val cache: File,
    private val bundled: (String) -> ByteArray,
    private val fetch: (String) -> ByteArray?,
) {
    fun deck(name: String): List<Card> = File(cache, "$name.json").takeIf { it.isFile }?.let { parsed(it.readBytes()) }
        ?: Decks.parse(bundled("$name.json").decodeToString())

    /** Downloads the decks that changed; they are played from the next start on. */
    fun refresh() {
        val latest = fetch(INDEX)?.let(::index) ?: return
        val own = index(bundled(INDEX)) ?: return
        cache.mkdirs()
        // Only the decks this version knows; a deck of a newer game would be of no use to it.
        own.forEach { (name, shipped) -> latest[name]?.let { update(name, shipped, it) } }
    }

    private fun update(name: String, shipped: String, wanted: String) {
        val file = File(cache, "$name.json")
        if (wanted == shipped) {
            file.delete()
        } else if (!file.isFile || hash(file.readBytes()) != wanted) {
            val bytes = fetch("$name.json")?.takeIf { hash(it) == wanted && parsed(it) != null } ?: return
            // Written aside first, so a half written deck is never read.
            val part = File(cache, "$name.part")
            part.writeBytes(bytes)
            Files.move(part.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    private fun index(bytes: ByteArray) = attempt { Decks.index(bytes.decodeToString()) }

    private fun parsed(bytes: ByteArray) = attempt { Decks.parse(bytes.decodeToString()).takeIf { it.isNotEmpty() } }

    private fun hash(bytes: ByteArray) =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun <T> attempt(read: () -> T): T? = try {
        read()
    } catch (@Suppress("SwallowedException") e: IllegalArgumentException) {
        // What a broken or foreign file throws.
        null
    } catch (@Suppress("SwallowedException") e: IOException) {
        null
    }

    private companion object {
        const val INDEX = "index.json"
    }
}
