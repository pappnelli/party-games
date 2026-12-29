package hu.partygames.core.content

import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/** One card is one entity with a text in each language, so every player can read it in their own. */
@Serializable
data class LocalizedText(val hu: String, val en: String) {
    operator fun get(language: Language): String = when (language) {
        Language.HU -> hu
        Language.EN -> en
    }
}

@Serializable
data class Card(
    val id: String,
    val text: LocalizedText,
    val tags: List<String> = emptyList(),
    val spice: Int = 0,
    val intimacy: Int = 0,
    /** How hard it is: 1 easy, 2 medium, 3 hard; 0 where nobody said. */
    val level: Int = 0,
)

object Decks {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(source: String): List<Card> = json.decodeFromString(ListSerializer(Card.serializer()), source)

    /** The list of decks: name to the SHA-256 of its file. */
    fun index(source: String): Map<String, String> =
        json.decodeFromString(MapSerializer(String.serializer(), String.serializer()), source)
}

/** Keeps only the cards the party is comfortable with. */
fun List<Card>.fitting(profile: PartyProfile): List<Card> =
    filter { it.spice <= profile.spice && it.intimacy <= profile.intimacy }
