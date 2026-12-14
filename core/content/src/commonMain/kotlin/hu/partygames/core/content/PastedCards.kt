package hu.partygames.core.content

import hu.partygames.core.model.Language
import hu.partygames.core.model.OwnCard

private const val WANTED = 20

/** What chat programs put in front of a line: "1.", "2)", "-", "*", "•". */
private val MARKER = Regex("""^\s*(\d{1,3}[.)]|[-*•–])\s+""")

private val WRAPPED = listOf("\"" to "\"", "„" to "”", "“" to "”", "**" to "**", "|" to "|")

/**
 * The words that ask any chat program for more cards of this deck, in the shape [pasted] reads. No key and
 * no server of ours is needed: the group asks in its own chat app and brings the answer back.
 */
fun EditableDeck.request(language: Language, tag: String): String {
    val hu = language == Language.HU
    val kind = tags.firstOrNull { it.tag == tag }?.label?.get(language)?.let { " ($it)" }.orEmpty()
    val parts = fields.map { it[language] }
    val shape = when {
        listed > 0 -> "${parts[0]}${join}${parts[1]}"
        fields.size > 1 -> parts.joinToString(" | ")
        else -> null
    }
    val asked = if (hu) {
        "Írj $WANTED új kártyát a(z) „${title[language]}”$kind nevű társasjátékhoz, magyarul. " +
            "Soronként egy kártya, számozás, bevezető és magyarázat nélkül."
    } else {
        "Write $WANTED new cards for the party game “${title[language]}”$kind, in English. " +
            "One card on each line, with no numbering, introduction or explanation."
    }
    if (shape == null) return asked
    return asked + if (hu) " Egy sor formája: $shape" else " Each line in this shape: $shape"
}

/** The cards in a pasted answer, one to a line. Lines that do not make a whole card are left out. */
fun EditableDeck.pasted(text: String, tag: String): List<OwnCard> = text.lineSequence()
    .map(::cleaned)
    .filter(String::isNotEmpty)
    .mapNotNull { line -> card(line, tag) }
    .distinct()
    .toList()

private fun cleaned(line: String): String {
    var words = line.replace(MARKER, "").trim()
    WRAPPED.forEach { (before, after) ->
        if (words.length > before.length + after.length && words.startsWith(before) && words.endsWith(after)) {
            words = words.removePrefix(before).removeSuffix(after).trim()
        }
    }
    return words
}

private fun EditableDeck.card(line: String, tag: String): OwnCard? {
    // A chat program's heading ("Here are your cards:") is not a card.
    val split = when {
        line.endsWith(":") -> emptyList()
        fields.size == 1 -> listOf(line)
        else -> line.split(join, limit = fields.size)
    }
    if (split.size != fields.size || split.any(String::isBlank)) return null
    val parts = split.mapIndexed { field, words -> words.trim().take(limit(field)) }
    return OwnCard(joined(parts), tag).takeIf(::accepts)
}
