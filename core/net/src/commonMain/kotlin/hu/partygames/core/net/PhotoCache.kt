package hu.partygames.core.net

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive

/*
 * Pictures are the only big thing in a room, and the whole room is sent after every change. A device that
 * can keep them gets each one once, and a short reference from then on. '#' cannot occur in a picture.
 */
private const val MARK = '#'
private const val PHOTOS = "photos"

private val GameSnapshot.photos: List<String>
    get() = ((shared as? JsonObject)?.get(PHOTOS) as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty()

private fun GameSnapshot.withPhotos(photos: List<String>): GameSnapshot {
    val fields: Map<String, JsonElement> = shared as JsonObject
    return copy(shared = JsonObject(fields + (PHOTOS to JsonArray(photos.map(::JsonPrimitive)))))
}

/** The sending side of one connection: remembers what the other end already has. */
class SentPhotos {
    private val known = mutableMapOf<String, String>()

    fun forget() = known.clear()

    /** Sends [room] through [push], which says whether it could take it. */
    fun send(room: ServerMessage.Room, push: (ServerMessage) -> Boolean) {
        val game = room.game
        // Back in the lobby the pictures are of no more use to anybody.
        if (game == null) forget()
        val photos = game?.photos.orEmpty()
        if (game == null || photos.isEmpty()) {
            push(room)
            return
        }
        val new = photos.filterNot { it in known }.distinct()
            .mapIndexed { index, photo -> photo to "$MARK${known.size + index}" }
            .toMap()
        val references = photos.map { known[it] ?: new.getValue(it) }
        val message = room.copy(
            game = game.withPhotos(references),
            newPhotos = new.entries.associate { (photo, id) -> id to photo },
        )
        if (push(message)) known.putAll(new)
    }
}

/** The receiving side: puts the pictures back where their references are. */
class PhotoCache {
    private val kept = mutableMapOf<String, String>()

    fun forget() = kept.clear()

    fun restore(room: ServerMessage.Room): ServerMessage.Room {
        val game = room.game
        if (game == null) forget()
        kept.putAll(room.newPhotos)
        val photos = game?.photos.orEmpty()
        return if (game == null || photos.none { it.startsWith(MARK) }) {
            room
        } else {
            val whole = photos.mapNotNull { if (it.startsWith(MARK)) kept[it] else it }
            room.copy(game = game.withPhotos(whole), newPhotos = emptyMap())
        }
    }
}
