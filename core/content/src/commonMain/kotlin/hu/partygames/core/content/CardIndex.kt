package hu.partygames.core.content

private val PLACEHOLDER = Regex("""\{\w+\}""")

/** A template with less fixed text than this would match almost anything. */
private const val ENOUGH_FIXED = 10

/**
 * Finds the card a text on the screen came from. A game may show a card whole, only the part before the
 * first "|" (the puzzle without its answer), or with a name filled into its placeholder.
 */
class CardIndex(cards: Iterable<Card>) {
    private val exact = HashMap<String, String>()
    private val templates = mutableListOf<Pair<Regex, String>>()

    init {
        val texts = cards.map { it.text.hu }
        // Whole texts first, so that a part of one card never hides another card.
        texts.forEach { exact[it] = it }
        texts.forEach { full ->
            val shown = full.substringBefore('|')
            if (shown !in exact) exact[shown] = full
            val fixed = shown.split(PLACEHOLDER)
            if (fixed.size > 1 && fixed.sumOf { it.length } >= ENOUGH_FIXED) {
                templates += Regex(fixed.joinToString(".+") { Regex.escape(it) }) to full
            }
        }
    }

    /** The full Hungarian text of the card, or null if this is not a card. */
    fun find(shown: String): String? = exact[shown] ?: templates.firstOrNull { it.first.matches(shown) }?.second
}
