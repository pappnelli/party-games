package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import kotlinx.serialization.Serializable

private const val SHORTEST = 2

/** A player's own words that stand on a screen, in the language of whoever typed them. */
@Serializable
data class TypedText(val text: String, val language: Language)

/** Everything this view puts into words. */
private fun TableView.words(): List<String> {
    val shown = buildList<LocalizedText> {
        title?.let { add(it) }
        info?.let { add(it) }
        status?.let { add(it) }
        addAll(secret)
        board.forEach { line ->
            add(line.text)
            addAll(line.notes)
        }
        (task as? Task.Pick)?.let { addAll(it.options) }
        (cards + hand).forEach { add(it.label) }
    }
    return shown.map { it.hu } + chain.mapNotNull { it.sentence }
}

/** [word] on its own, not as a part of a longer word. */
private fun String.mentions(word: String): Boolean =
    generateSequence(indexOf(word, ignoreCase = true).takeIf { it >= 0 }) { from ->
        indexOf(word, from + 1, ignoreCase = true).takeIf { it >= 0 }
    }.any { at ->
        getOrNull(at - 1)?.isLetterOrDigit() != true && getOrNull(at + word.length)?.isLetterOrDigit() != true
    }

/**
 * Which of the [typed] texts can be read on this view. Names are left alone, and so are numbers and
 * single letters.
 */
internal fun TableView.typedAmong(typed: Map<String, Language>): List<TypedText> {
    if (typed.isEmpty()) return emptyList()
    val names = players.map { it.name.lowercase() }.toSet()
    val shown = words()
    return typed.entries
        .filter { (text, _) -> text.count { it.isLetter() } >= SHORTEST && text.lowercase() !in names }
        .filter { (text, _) -> shown.any { it.mentions(text) } }
        .map { TypedText(it.key, it.value) }
}
