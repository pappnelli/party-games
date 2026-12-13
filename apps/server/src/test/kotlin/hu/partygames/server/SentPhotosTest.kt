package hu.partygames.server

import hu.partygames.core.model.Scoreboard
import hu.partygames.core.net.GameSnapshot
import hu.partygames.core.net.NetJson
import hu.partygames.core.net.PhotoCache
import hu.partygames.core.net.SentPhotos
import hu.partygames.core.net.ServerMessage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

class SentPhotosTest {
    // As big as a shrunken picture on its way.
    private val dog = "d".repeat(60_000)
    private val cat = "c".repeat(60_000)

    private fun room(vararg photos: String) = ServerMessage.Room(
        members = emptyList(),
        host = true,
        game = GameSnapshot(
            game = "photo-challenge",
            shared = JsonObject(mapOf("photos" to JsonArray(photos.map(::JsonPrimitive)))),
            seats = emptyMap(),
            board = Scoreboard(),
        ),
    )

    private class Wire {
        val sender = SentPhotos()
        val receiver = PhotoCache()
        var bytes = 0
        var full = false

        /** What the other end shows after [room] has crossed the wire, or null if it was not taken. */
        fun cross(room: ServerMessage.Room): ServerMessage.Room? {
            var arrived: ServerMessage.Room? = null
            sender.send(room) { message ->
                if (!full) {
                    val text = NetJson.encodeToString(ServerMessage.serializer(), message)
                    bytes += text.length
                    val read = NetJson.decodeFromString(ServerMessage.serializer(), text)
                    arrived = receiver.restore(read as ServerMessage.Room)
                }
                !full
            }
            return arrived
        }
    }

    @Test
    fun eachPictureCrossesOnce() {
        val wire = Wire()
        assertEquals(room(dog), wire.cross(room(dog)))
        assertEquals(room(dog, cat), wire.cross(room(dog, cat)))
        repeat(20) { assertEquals(room(cat, dog), wire.cross(room(cat, dog))) }
        assertTrue(wire.bytes < 130_000, "${wire.bytes} bytes for two pictures shown 22 times")
    }

    @Test
    fun whatCouldNotBeSentIsSentAgain() {
        val wire = Wire()
        wire.full = true
        wire.cross(room(dog))
        wire.full = false
        assertEquals(room(dog), wire.cross(room(dog)))
    }

    @Test
    fun theLobbyStartsAfresh() {
        val wire = Wire()
        wire.cross(room(dog))
        val lobby = ServerMessage.Room(emptyList(), host = true)
        assertEquals(lobby, wire.cross(lobby))
        assertEquals(room(cat), wire.cross(room(cat)))
    }
}
