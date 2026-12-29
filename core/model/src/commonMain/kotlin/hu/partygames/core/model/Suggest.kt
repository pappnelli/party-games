package hu.partygames.core.model

import kotlin.random.Random

/** Why a game is offered next. */
enum class Why { LOVED, OPENER, CROWD, FINALE, CHANGE, UNTRIED, FITS }

data class Suggestion(val id: String, val why: Why)

/** What is known about the evening when somebody asks what to play next. */
data class Mood(
    val players: Int,
    val habits: Habits = emptyMap(),
    /** The games played tonight, in order. */
    val tonight: List<String> = emptyList(),
)

private const val SHORT = 8
private const val LONG = 12
private const val LATE = 5
private const val BIG_CROWD = 6
private const val FOR_MANY = 4

/** How much each reason counts. A game played tonight comes back only when nothing else is left. */
private const val LOVED = 3f
private const val CHANGE = 0.9f
private const val UNTRIED = 0.7f
private const val OPENER = 1.2f
private const val CROWD = 1f
private const val FINALE = 1.2f
private const val REPEATED = 6f
private const val LUCK = 1.2f

/** A game to choose from, with how few can play it. */
data class Choice(val game: MixCandidate, val least: Int)

/**
 * The [count] games that suit this moment best, each of another kind if possible. They must fit the number of
 * players already.
 */
fun suggest(from: List<Choice>, mood: Mood, random: Random, count: Int = 3): List<Suggestion> {
    val last = from.firstOrNull { it.game.id == mood.tonight.lastOrNull() }?.game?.family
    val ranked = from.map { choice ->
        val reasons = reasons(choice, mood, last)
        val repeated = if (choice.game.id in mood.tonight) REPEATED else 0f
        val score = reasons.values.sum() - repeated + random.nextFloat() * LUCK
        val whys = reasons.filterValues { it > 0 }.entries.sortedByDescending { it.value }.map { it.key }
        Triple(choice.game, whys, score)
    }.sortedByDescending { it.third }
    val varied = ranked.distinctBy { it.first.family }
    // Three times the same sentence would say nothing: each game gets its best reason that is not taken yet.
    val said = mutableSetOf<Why>()
    return (varied + (ranked - varied.toSet())).take(count).map { (game, whys, _) ->
        val why = whys.firstOrNull { it !in said } ?: Why.FITS
        said += why
        Suggestion(game.id, why)
    }
}

private fun reasons(choice: Choice, mood: Mood, last: String?): Map<Why, Float> {
    val game = choice.game
    val habit = mood.habits[game.id]
    val played = mood.tonight.size
    fun worth(weight: Float, given: Boolean) = if (given) weight else 0f
    return mapOf(
        Why.LOVED to LOVED * (habit?.liking ?: 0f),
        Why.OPENER to worth(OPENER, played == 0 && game.minutes <= SHORT),
        Why.CROWD to worth(CROWD, mood.players >= BIG_CROWD && choice.least >= FOR_MANY),
        Why.FINALE to worth(FINALE, played >= LATE && game.minutes >= LONG),
        Why.CHANGE to worth(CHANGE, last != null && game.family != last),
        Why.UNTRIED to worth(UNTRIED, habit == null),
    )
}
