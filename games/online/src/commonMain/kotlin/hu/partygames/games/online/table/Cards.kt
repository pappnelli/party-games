@file:Suppress("MatchingDeclarationName")

package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.content.fitting
import hu.partygames.core.engine.GameMeta
import hu.partygames.core.engine.RuleSchema
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.model.PlayerId

object TableRules {
    const val ROUNDS = "rounds"
    const val SECONDS = "seconds"
}

internal fun rounds(vararg options: Int, default: Int) =
    RuleSetting.Choice(TableRules.ROUNDS, options.toList(), default)

internal fun schema(vararg settings: RuleSetting) = RuleSchema(settings.toList())

internal fun meta(id: String, min: Int, max: Int = 20) = GameMeta(id, min, max)

internal fun List<Card>.shuffledFor(context: SetupContext): List<Card> =
    fitting(context.profile).shuffled(context.random)

/** The card of a round; short decks start over. */
internal fun List<Card>.of(round: Int): Card = this[(round - 1) % size]

/** Cards written as "a|b|c" hold several texts in one. */
internal fun Card.parts(): List<LocalizedText> {
    val hu = text.hu.split('|')
    val en = text.en.split('|')
    return hu.indices.map { LocalizedText(hu[it], en.getOrElse(it) { hu[it] }) }
}

/** The index a "pick one" reply holds, if it is one of the [size] options. */
internal fun List<String>.choice(size: Int): Int? = firstOrNull()?.toIntOrNull()?.takeIf { it in 0 until size }

/** "Got it" for steps where players only have to read their secret. */
internal val Ready = Task.Pick(listOf(text("Megvan, jöhet", "Got it")))

/** Whom most replies point at; empty without replies. */
internal fun <T> Iterable<T>.mostChosen(): Set<T> {
    val counts = groupingBy { it }.eachCount()
    return counts.filterValues { it == counts.values.maxOrNull() }.keys
}

/** Everybody gets the same points. */
internal fun Iterable<PlayerId>.each(points: Int): Map<PlayerId, Int> = associateWith { points }

/** The same cards with another one in the place of [round]'s; null where there is no other. */
internal fun <T> List<T>.swapped(round: Int): List<T>? {
    if (size < 2) return null
    val at = (round - 1) % size
    val cards = toMutableList()
    if (at < lastIndex) cards.add(cards.removeAt(at)) else cards[at] = cards[0].also { cards[0] = cards[at] }
    return cards
}
