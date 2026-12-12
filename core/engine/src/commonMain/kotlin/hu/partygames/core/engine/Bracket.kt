package hu.partygames.core.engine

/**
 * A knockout draw: entrants meet in pairs, the winners go on to the next round, and with an odd number the
 * last one gets a free pass.
 */
data class Bracket<T>(
    /** Who is still to play in this round. */
    val waiting: List<T>,
    /** Who has already got through to the next one. */
    val through: List<T> = emptyList(),
) {
    /** The two who play next, or null once there is a champion. */
    val match: Pair<T, T>? get() = if (waiting.size < 2) null else waiting[0] to waiting[1]

    val champion: T? get() = if (match == null) (waiting + through).singleOrNull() else null

    /** How many are still in. */
    val left: Int get() = waiting.size + through.size

    fun winner(entrant: T): Bracket<T> {
        require(entrant == match?.first || entrant == match?.second) { "Not in this match" }
        val rest = waiting.drop(2)
        val on = through + entrant
        return if (rest.size >= 2) Bracket(rest, on) else Bracket(on + rest)
    }
}
