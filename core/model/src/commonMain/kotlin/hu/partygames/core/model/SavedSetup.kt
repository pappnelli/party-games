package hu.partygames.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class SavedPlayer(val name: String, val language: Language, val facts: Map<String, String> = emptyMap())

/** A seat in a room: [token] proves to [server] that it is this device's; [at] is when it was taken. */
@Serializable
data class SavedRoom(
    val server: String,
    val code: String,
    val token: String,
    val at: Long,
    /** This device opened it, rather than coming into somebody else's. */
    val opened: Boolean = false,
)

/** A company that plays together again, saved under a name with the mood it likes. */
@Serializable
data class SavedGroup(
    val name: String,
    val players: List<SavedPlayer>,
    val profile: PartyProfile = PartyProfile(),
    /** Null in a group saved before its rules were kept with it. */
    val houseRules: Map<String, Int>? = null,
    val houseTexts: Map<String, String>? = null,
    /** Own packs this company leaves out; those made later play, as new packs do. */
    val packsOff: List<String>? = null,
)

/** What we remember between two parties, so nobody has to type the names again. */
@Serializable
data class SavedSetup(
    val language: Language,
    val players: List<SavedPlayer> = emptyList(),
    val profile: PartyProfile = PartyProfile(),
    val houseRules: Map<String, Int> = emptyMap(),
    val houseTexts: Map<String, String> = emptyMap(),
    val night: Map<String, NightRecord> = emptyMap(),
    val together: Together = Together(),
    val chaosOn: Boolean = false,
    val ownChaos: List<String> = emptyList(),
    val bilingual: Boolean = true,
    val onlineSeats: List<SavedPlayer> = emptyList(),
    val packs: List<OwnPack> = emptyList(),
    val ruleSets: List<RuleBundle> = emptyList(),
    val room: SavedRoom? = null,
    val groups: List<SavedGroup> = emptyList(),
    val reducedMotion: Boolean = false,
    val lowPower: Boolean = false,
    val bigText: Boolean = false,
    val sound: Boolean = true,
    val waterReminder: Boolean = true,
    val onboarded: Boolean = true,
    /** The Hungarian texts of the cards the group marked as bad. */
    val badCards: List<String> = emptyList(),
    /** Cards already shown, as hashes of their Hungarian text, the oldest first. */
    val seenCards: List<Int> = emptyList(),
    val stage: EveningStage = EveningStage.BEFORE,
    /** When the last game of the evening ended, in milliseconds since 1970. */
    val lastPlayed: Long = 0,
    /** Earlier evenings, the latest first. */
    val pastNights: List<PastNight> = emptyList(),
    val habits: Habits = emptyMap(),
    /** The teams of the evening by name. */
    val teams: Map<String, Int> = emptyMap(),
) {
    fun encode(): String = json.encodeToString(serializer(), this)

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /** Returns null for damaged or outdated data instead of crashing the app. */
        fun decode(text: String): SavedSetup? = try {
            json.decodeFromString(serializer(), text)
        } catch (_: IllegalArgumentException) {
            // SerializationException and the range checks of PartyProfile are both of this type.
            null
        }
    }
}
