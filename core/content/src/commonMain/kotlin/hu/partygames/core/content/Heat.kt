package hu.partygames.core.content

import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.model.PartyProfile

/** How daring the cards of one game are: as the party is set, or one level picked for this game. */
object Heat {
    const val KEY = "heat"
    const val AS_PARTY = 0
    const val LIGHT = 1
    const val PERSONAL = 2
    const val SPICY = 3

    /** From mild to daring while the game lasts, within what the party allows. */
    const val RISING = 4

    // Rising comes second: the last choices of a long row are off the screen until it is scrolled.
    val setting = RuleSetting.Choice(KEY, listOf(AS_PARTY, RISING, LIGHT, PERSONAL, SPICY), AS_PARTY)

    /** For games that need a single card, so nothing can rise. */
    val steady = RuleSetting.Choice(KEY, listOf(AS_PARTY, LIGHT, PERSONAL, SPICY), AS_PARTY)
}

/** A level picked for one game may be bolder than the party's own setting. */
fun PartyProfile.heated(rules: Map<String, Int>): PartyProfile = when (rules[Heat.KEY]) {
    Heat.PERSONAL -> copy(spice = maxOf(spice, 1), intimacy = maxOf(intimacy, 1))
    Heat.SPICY -> copy(spice = maxOf(spice, 3), intimacy = maxOf(intimacy, 1))
    else -> this
}

/** The cards of the picked level; all of them if there is none of that kind. */
fun List<Card>.ofHeat(level: Int): List<Card> = filter {
    when (level) {
        Heat.LIGHT -> it.spice == 0
        Heat.PERSONAL -> it.spice == 1
        Heat.SPICY -> it.spice >= 2
        else -> true
    }
}.ifEmpty { this }
