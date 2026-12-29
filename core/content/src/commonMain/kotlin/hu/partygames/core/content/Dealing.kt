package hu.partygames.core.content

import hu.partygames.core.engine.RuleSet
import hu.partygames.core.engine.SetupContext

/** The cards of the picked level; all of them if there is none of that kind. */
private fun List<Card>.ofGrade(grade: Int): List<Card> =
    if (grade in Grade.EASY..Grade.HARD) filter { it.level == grade || it.level == 0 }.ifEmpty { this } else this

/**
 * A shuffled deck laid out so that its first [planned] cards climb from the lowest [step] to the highest,
 * an equal share of each. What is left follows from the highest step down.
 */
private fun List<Card>.climbing(planned: Int, step: (Card) -> Int): List<Card> {
    val piles = groupBy(step).entries.sortedBy { it.key }.map { it.value }
    val shares = piles.indices.map { (it + 1) * planned / piles.size - it * planned / piles.size }
    val climb = piles.zip(shares).flatMap { (pile, share) -> pile.take(share) }
    val rest = piles.zip(shares).asReversed().flatMap { (pile, share) -> pile.drop(share) }
    return climb + rest
}

private fun List<Card>.picked(rules: RuleSet, planned: Int): List<Card> {
    val grade = rules.find(Grade.KEY) ?: Grade.MIXED
    val heat = rules.find(Heat.KEY) ?: Heat.AS_PARTY
    val cards = ofGrade(grade).ofHeat(heat)
    return when {
        grade == Grade.RISING -> cards.climbing(planned) { if (it.level == 0) Grade.MEDIUM else it.level }
        heat == Heat.RISING -> cards.climbing(planned) { it.spice }
        else -> cards
    }
}

/** The deck of a game that will use about [planned] cards: fitting the party and the picked level, shuffled. */
fun List<Card>.dealt(context: SetupContext, planned: Int): List<Card> =
    fitting(context.profile).shuffled(context.random).picked(context.rules, planned)

/** Like [dealt], but a level with fewer than [needed] cards gives way to the whole deck. */
fun List<Card>.dealtEnough(context: SetupContext, needed: Int): List<Card> {
    val cards = fitting(context.profile).shuffled(context.random)
    return cards.picked(context.rules, needed).takeIf { it.size >= needed } ?: cards
}
