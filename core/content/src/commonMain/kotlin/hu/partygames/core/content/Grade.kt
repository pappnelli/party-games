package hu.partygames.core.content

import hu.partygames.core.engine.RuleSetting

/** How hard the cards of one game are. Cards without a level, such as the players' own, suit every choice. */
object Grade {
    const val KEY = "grade"
    const val MIXED = 0
    const val EASY = 1
    const val MEDIUM = 2
    const val HARD = 3

    /** From easy to hard while the game lasts. */
    const val RISING = 4

    // Rising comes second: the last choices of a long row are off the screen until it is scrolled.
    val setting = RuleSetting.Choice(KEY, listOf(MIXED, RISING, EASY, MEDIUM, HARD), MIXED)

    /** For games that deal all their cards at once, so nothing can rise. */
    val steady = RuleSetting.Choice(KEY, listOf(MIXED, EASY, MEDIUM, HARD), MIXED)
}
