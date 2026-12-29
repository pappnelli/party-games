package hu.partygames.core.model

import kotlin.random.Random

/** A game the mix may choose: its kind and how long a short round of it usually takes. */
data class MixCandidate(val id: String, val family: String, val minutes: Int)

const val MIX_MINUTES = 45
private const val MIX_SLACK = 5

/** What the mix should be like. */
data class MixWish(
    val minutes: Int = MIX_MINUTES,
    /** The kinds of game to choose from while they last; empty for anything. */
    val mood: Set<String> = emptySet(),
    /** A kind to begin with. */
    val opening: Set<String> = emptySet(),
    /** How much the company likes a game; what was played tonight counts against it. */
    val taste: (String) -> Float = { 0f },
)

/**
 * Fills the wished time with games of as many kinds as possible, and builds the evening up: something short to
 * begin with, longer and longer games, and the biggest one at the end.
 */
fun planMix(candidates: List<MixCandidate>, random: Random, wish: MixWish = MixWish()): List<MixCandidate> {
    val scores = candidates.associateWith { random.nextFloat() + wish.taste(it.id) }
    val best = candidates.sortedByDescending { scores.getValue(it) }
    val opener = best.firstOrNull { it.family in wish.opening }
    val (fitting, others) = best.partition { wish.mood.isEmpty() || it.family in wish.mood }
    val queue = (listOfNotNull(opener) + oneOfEach(fitting) + oneOfEach(others)).distinct()

    var total = 0
    val chosen = queue.filter { game ->
        val fits = total < wish.minutes - MIX_SLACK && total + game.minutes <= wish.minutes + MIX_SLACK
        if (fits) total += game.minutes
        fits
    }
    return builtUp(chosen, wish.opening)
}

/** One game of each kind, then a second one of each, and so on. */
private fun oneOfEach(games: List<MixCandidate>): List<MixCandidate> {
    val families = games.groupBy { it.family }.values
    val rounds = families.maxOfOrNull { it.size } ?: 0
    return (0 until rounds).flatMap { round -> families.mapNotNull { it.getOrNull(round) } }
}

/** From the shortest to the longest, with no two of a kind next to each other if it can be helped. */
private fun builtUp(games: List<MixCandidate>, opening: Set<String>): List<MixCandidate> {
    // The game to open with cannot be the big finish as well.
    val finale = games.maxWithOrNull(compareBy({ it.family !in opening }, { it.minutes })) ?: return games
    val left = (games - finale).sortedWith(compareBy({ it.family !in opening }, { it.minutes })).toMutableList()
    val order = mutableListOf<MixCandidate>()
    while (left.isNotEmpty()) {
        val next = left.firstOrNull { it.family != order.lastOrNull()?.family } ?: left.first()
        left.remove(next)
        order += next
    }
    return order + finale
}
