package hu.partygames.core.model

import kotlin.random.Random

/** A game the mix may choose: its kind and how long a short round of it usually takes. */
data class MixCandidate(val id: String, val family: String, val minutes: Int)

const val MIX_MINUTES = 45
private const val MIX_SLACK = 5

/**
 * Fills about [MIX_MINUTES] minutes, taking one game of each family before repeating any.
 * Families listed in [preferred] come first.
 */
fun planMix(candidates: List<MixCandidate>, random: Random, preferred: Set<String> = emptySet()): List<MixCandidate> {
    val families = candidates.groupBy { it.family }.values
        .map { it.shuffled(random) }
        .shuffled(random)
        .sortedByDescending { it.first().family in preferred }
    val rounds = families.maxOfOrNull { it.size } ?: 0
    val queue = (0 until rounds).flatMap { round -> families.mapNotNull { it.getOrNull(round) } }

    var total = 0
    return queue.filter { game ->
        val fits = total < MIX_MINUTES - MIX_SLACK && total + game.minutes <= MIX_MINUTES + MIX_SLACK
        if (fits) total += game.minutes
        fits
    }
}
