package hu.partygames.core.model

import kotlinx.serialization.Serializable

/** What this company did with one game so far: the app learns from it what they like. */
@Serializable
data class Habit(
    val started: Int = 0,
    val finished: Int = 0,
    /** Asked for once more right after the end. */
    val again: Int = 0,
    /** Given up soon after the start. */
    val dropped: Int = 0,
) {
    /** Above zero they like it, below zero they do not; it takes a few games to be sure. */
    val liking: Float get() = (finished + AGAIN * again - DROPPED * dropped) / (started + DOUBT)

    private companion object {
        const val AGAIN = 2f
        const val DROPPED = 3f
        const val DOUBT = 2f
    }
}

typealias Habits = Map<String, Habit>

fun Habits.with(game: String, change: Habit.() -> Habit): Habits = this + (game to (this[game] ?: Habit()).change())

/** [usual] games with the ones the company likes at the front, and those they keep giving up left out. */
fun Habits.favourites(usual: List<String>): List<String> {
    val liked = filterValues { it.liking >= LIKED }.entries.sortedByDescending { it.value.liking }.map { it.key }
    return (liked + usual).distinct().filterNot { (this[it]?.liking ?: 0f) < 0 }
}

/** One finished game alone is not a habit yet; two of them, or one asked for again, is. */
internal const val LIKED = 0.5f
