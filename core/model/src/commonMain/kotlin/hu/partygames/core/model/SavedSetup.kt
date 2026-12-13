package hu.partygames.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class SavedPlayer(val name: String, val language: Language, val facts: Map<String, String> = emptyMap())

/** What we remember between two parties, so nobody has to type the names again. */
@Serializable
data class SavedSetup(
    val language: Language,
    val players: List<SavedPlayer> = emptyList(),
    val profile: PartyProfile = PartyProfile(),
    val houseRules: Map<String, Int> = emptyMap(),
    val houseTexts: Map<String, String> = emptyMap(),
    val night: Map<String, NightRecord> = emptyMap(),
    val chaosOn: Boolean = false,
    val ownChaos: List<String> = emptyList(),
    val bilingual: Boolean = true,
    val serverAddress: String = "",
    val onlineSeats: List<SavedPlayer> = emptyList(),
    val packs: List<OwnPack> = emptyList(),
    val ruleSets: List<RuleBundle> = emptyList(),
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
