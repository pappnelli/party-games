package hu.partygames.server

import hu.partygames.core.content.Card
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Longer strings are drawings and the like, never a card. */
private const val LONGEST_TEXT = 500

/** Shorter pieces would be found in any sentence. */
private const val SHORTEST_PIECE = 8

private val Gaps = Regex("""\||\{[^}]*\}""")

private fun JsonElement.texts(into: MutableSet<String>) {
    when (this) {
        is JsonObject -> values.forEach { it.texts(into) }
        is JsonArray -> forEach { it.texts(into) }
        is JsonPrimitive -> if (isString && content.length <= LONGEST_TEXT) into.add(content)
    }
}

/** Whether all the fixed words of the card stand in [text]; names fill the gaps of a template. */
private fun Card.readsIn(pieces: List<String>, text: String) = pieces.all { it in text }

/**
 * The hashes of the cards of [deck] that can be read in what the devices were sent. Finding them there
 * works for every game, whatever it does with its cards.
 */
fun shownCards(deck: List<Card>, views: List<JsonElement>): List<Int> {
    val texts = mutableSetOf<String>()
    views.forEach { it.texts(texts) }
    return deck.filter { card ->
        val pieces = card.text.hu.split(Gaps).map(String::trim).filter(String::isNotEmpty)
        pieces.sumOf { it.length } >= SHORTEST_PIECE && texts.any { card.readsIn(pieces, it) }
    }.map { it.text.hu.hashCode() }
}
