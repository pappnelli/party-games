package hu.partygames.core.engine

import kotlin.random.Random

/**
 * Draws lots among [fingers] fingers. With one team the answer marks a single starter with 0 and the rest
 * with null; with more, everyone gets a team, the sizes differing by one at most.
 */
fun drawFingers(fingers: Int, teams: Int, random: Random): List<Int?> {
    val order = (0 until fingers).shuffled(random)
    val result = MutableList<Int?>(order.size) { null }
    order.forEachIndexed { turn, finger ->
        result[finger] = when {
            teams > 1 -> turn % teams
            turn == 0 -> 0
            else -> null
        }
    }
    return result
}
