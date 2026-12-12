package hu.partygames.app

import java.io.File
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DeckUpdatesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun deck(text: String) = """[{"id":"a","text":{"hu":"$text","en":"$text"}}]""".toByteArray()

    private fun index(deck: ByteArray): ByteArray {
        val hash = MessageDigest.getInstance("SHA-256").digest(deck).joinToString("") { "%02x".format(it) }
        return """{"x":"$hash"}""".toByteArray()
    }

    private fun updates(cache: File, server: Map<String, ByteArray>): DeckUpdates {
        val app = mapOf("x.json" to deck("old"), "index.json" to index(deck("old")))
        return DeckUpdates(cache, app::getValue, server::get)
    }

    private fun DeckUpdates.text() = deck("x").single().text.en

    @Test
    fun aChangedDeckReplacesTheBundledOneAndSurvivesGoingOffline() {
        val cache = folder.newFolder()
        updates(cache, mapOf("x.json" to deck("new"), "index.json" to index(deck("new")))).refresh()
        val offline = updates(cache, emptyMap())
        offline.refresh()
        assertEquals("new", offline.text())
    }

    @Test
    fun aDeckThatDoesNotMatchItsFingerprintIsNotKept() {
        val updates = updates(folder.newFolder(), mapOf("x.json" to deck("odd"), "index.json" to index(deck("new"))))
        updates.refresh()
        assertEquals("old", updates.text())
    }

    @Test
    fun goingBackToTheBundledTextDropsTheDownload() {
        val cache = folder.newFolder()
        updates(cache, mapOf("x.json" to deck("new"), "index.json" to index(deck("new")))).refresh()
        updates(cache, mapOf("index.json" to index(deck("old")))).refresh()
        assertEquals("old", updates(cache, emptyMap()).text())
    }
}
