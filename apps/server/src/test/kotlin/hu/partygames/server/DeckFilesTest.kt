package hu.partygames.server

import hu.partygames.core.content.Decks
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import java.net.HttpURLConnection
import java.net.URI
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class DeckFilesTest {
    private fun request(port: Int, path: String): Pair<Int, ByteArray> {
        val connection = URI("http://127.0.0.1:$port$path").toURL().openConnection() as HttpURLConnection
        val code = connection.responseCode
        return code to if (code == 200) connection.inputStream.use { it.readBytes() } else ByteArray(0)
    }

    @Test
    fun theDecksMatchTheirFingerprintsAndNothingElseIsServed() = runBlocking {
        val server = embeddedServer(Netty, port = 0, host = "127.0.0.1") { partyServer() }.start()
        try {
            val port = server.engine.resolvedConnectors().first().port
            val index = Decks.index(request(port, "/decks/v1/index.json").second.decodeToString())
            assertTrue("never-have-i-ever" in index)
            val deck = request(port, "/decks/v1/never-have-i-ever.json").second
            val hash = MessageDigest.getInstance("SHA-256").digest(deck).joinToString("") { "%02x".format(it) }
            assertEquals(index["never-have-i-ever"], hash)
            assertEquals(404, request(port, "/decks/v1/nothing.json").first)
            assertEquals(404, request(port, "/decks/v1/..%2Fweb.json").first)
        } finally {
            server.stop(0, 0)
        }
    }
}
