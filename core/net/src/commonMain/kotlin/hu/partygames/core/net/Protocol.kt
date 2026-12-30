package hu.partygames.core.net

import hu.partygames.core.model.Language
import hu.partygames.core.model.OwnPack
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.core.model.Scoreboard
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/** The one JSON setup both ends use. */
val NetJson = Json { ignoreUnknownKeys = true }

const val DEFAULT_PORT = 8080

/** Raise it whenever an older app could no longer play with a newer server, or the other way round. */
const val PROTOCOL_VERSION = 1

/** A person at a device. One device may seat several (they pass it around) or none (a big screen). */
@Serializable
data class Seat(
    val name: String,
    val language: Language,
    /** The optional profile card: question key to answer. */
    val facts: Map<String, String> = emptyMap(),
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
sealed interface ClientMessage {
    @Serializable
    @SerialName("create")
    data class Create(
        val seats: List<Seat>,
        @EncodeDefault val version: Int = PROTOCOL_VERSION,
        /** The device keeps pictures, so they need to be sent only once; see [PhotoCache]. */
        val keepsPhotos: Boolean = false,
        /** The token of the room this device opened before: a device has one room, so that one closes. */
        val replaces: String? = null,
    ) : ClientMessage

    @Serializable
    @SerialName("join")
    data class Join(
        val code: String,
        val seats: List<Seat>,
        @EncodeDefault val version: Int = PROTOCOL_VERSION,
        val keepsPhotos: Boolean = false,
    ) : ClientMessage

    /** Takes back the same seats after the connection dropped. */
    @Serializable
    @SerialName("rejoin")
    data class Rejoin(val code: String, val token: String, val keepsPhotos: Boolean = false) : ClientMessage

    @Serializable
    @SerialName("start")
    data class Start(
        val game: String,
        val profile: PartyProfile,
        val rules: Map<String, Int> = emptyMap(),
        /** Rules written in the host's own words, such as an own board. */
        val texts: Map<String, String> = emptyMap(),
        /** The host's own cards, to be mixed into the server's decks. */
        val packs: List<OwnPack> = emptyList(),
        /** Cards the host marked as bad, by their Hungarian text; the server leaves them out. */
        val badCards: List<String> = emptyList(),
        /** Hashes of the Hungarian texts the host's phone has shown lately, the oldest first. */
        val seen: List<Int> = emptyList(),
    ) : ClientMessage

    @Serializable
    @SerialName("act")
    data class Act(val action: JsonElement) : ClientMessage

    /**
     * The extra rules the host's device has in force, so that every screen can show them. Only keys travel; each
     * device has the words. Send it only to a server that said it [ServerMessage.Welcome.relaysTwists].
     */
    @Serializable
    @SerialName("twists")
    data class Twists(val game: String, val keys: List<String>) : ClientMessage

    /** Back to the lobby. */
    @Serializable
    @SerialName("endGame")
    data object EndGame : ClientMessage

    @Serializable
    @SerialName("leave")
    data object Leave : ClientMessage

    /** The one who opened the room closes it for everybody. */
    @Serializable
    @SerialName("close")
    data object Close : ClientMessage

    /**
     * Who plays on this device now, and what they said about themselves. Send it only to a server that said it
     * [ServerMessage.Welcome.takesSeats].
     */
    @Serializable
    @SerialName("seats")
    data class Seats(val seats: List<Seat>) : ClientMessage

    /** Asks for the server's time; [sent] comes back so the round trip can be measured. */
    @Serializable
    @SerialName("ping")
    data class Ping(val sent: Long) : ClientMessage
}

@Serializable
data class Member(val player: Player, val connected: Boolean)

/** What one device may know about the running game. */
@Serializable
data class GameSnapshot(
    val game: String,
    val shared: JsonElement,
    /** A private view for every seat of this device. */
    val seats: Map<PlayerId, JsonElement>,
    val board: Scoreboard,
)

enum class NetError {
    NO_SUCH_ROOM,
    ROOM_FULL,
    NOT_ALLOWED,
    WRONG_PLAYER_COUNT,
    NO_CARDS,
    BAD_MESSAGE,
    OUTDATED,
    TOO_MANY,
    ROOM_CLOSED,
}

@Serializable
sealed interface ServerMessage {
    @Serializable
    @SerialName("welcome")
    data class Welcome(
        val code: String,
        val token: String,
        val seats: List<PlayerId>,
        /** False from a server older than [ClientMessage.Twists]. */
        val relaysTwists: Boolean = false,
        /** False from a server older than [ClientMessage.Seats]. */
        val takesSeats: Boolean = false,
    ) : ServerMessage

    /** The whole state of the room, sent after every change, so a late or returning device needs nothing else. */
    @Serializable
    @SerialName("room")
    data class Room(
        val members: List<Member>,
        val host: Boolean,
        val game: GameSnapshot? = null,
        /** Pictures this device does not have yet, by the reference the game's view uses. */
        val newPhotos: Map<String, String> = emptyMap(),
        /** Keys of the host's extra rules for the running game. */
        val twists: List<String> = emptyList(),
        /** Only for the host: what the others said about themselves, for the games on one phone. */
        val facts: Map<PlayerId, Map<String, String>> = emptyMap(),
    ) : ServerMessage

    @Serializable
    @SerialName("failed")
    data class Failed(val reason: NetError) : ServerMessage

    @Serializable
    @SerialName("pong")
    data class Pong(val sent: Long, val server: Long) : ServerMessage
}
