package hu.partygames.core.model

import kotlinx.serialization.Serializable

/**
 * A card somebody wrote.
 *
 * @param text the Hungarian words, or the only ones; the parts of cards with several texts are joined with '|'.
 * @param tag what kind of card it is, in decks that have kinds.
 * @param en the English words; blank if the card says the same in both languages.
 */
@Serializable
data class OwnCard(val text: String, val tag: String = "", val en: String = "")

/**
 * The group's own cards for one deck.
 *
 * @param only play these instead of the built-in cards, once there are enough of them.
 */
@Serializable
data class OwnPack(
    val id: String,
    val name: String,
    val deck: String,
    val cards: List<OwnCard> = emptyList(),
    val only: Boolean = false,
    val on: Boolean = true,
) {
    /** What is accepted from somebody else. */
    fun trimmed() = copy(
        name = name.take(MAX_NAME),
        cards = cards.take(MAX_CARDS).map {
            OwnCard(it.text.take(MAX_TEXT), it.tag.take(MAX_NAME), it.en.take(MAX_TEXT))
        },
    )

    companion object {
        const val MAX_NAME = 40
        const val MAX_CARDS = 300
        const val MAX_TEXT = 200
    }
}

private const val SENT_PACKS = 10
private const val SENT_CARDS = 600

/** As much as one game may be started with: what a phone sends and what the server takes. */
fun List<OwnPack>.forSending(): List<OwnPack> {
    var room = SENT_CARDS
    return take(SENT_PACKS).map { pack ->
        val trimmed = pack.trimmed()
        trimmed.copy(cards = trimmed.cards.take(room)).also { room -= it.cards.size }
    }
}

/** A saved set of house rules of one game, such as "Peti's King's Cup". */
@Serializable
data class RuleBundle(
    val name: String,
    val game: String,
    val numbers: Map<String, Int> = emptyMap(),
    val texts: Map<String, String> = emptyMap(),
)
