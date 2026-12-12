package hu.partygames.games.online.table

import kotlinx.serialization.Serializable

/** One line on the sheet: x and y in turns, in thousandths of the sheet's side. */
@Serializable
data class Ink(val points: List<Int>, val color: Int = 0)

/** A drawing everybody may see. [replay] draws it line by line, as it was made. */
@Serializable
data class Drawing(val lines: List<Ink>, val replay: Boolean = false)

/**
 * Who may draw now. [ink] is the colour forced on them, or null if they choose; [live] sends a line while
 * it is still being drawn, for games where the others are watching.
 */
data class Pen(val lines: Int, val ink: Int? = null, val live: Boolean = false)

const val INK_COUNT = 10
private const val MAX_POINTS = 4000
private const val SIDE = 1000

internal const val LINE = "line"
internal const val UNDO = "undo"
internal const val DONE = "done"

/** The sheet after ["line", "x y x y …", "new" or "more", colour] or ["undo"]; unchanged if it does not fit. */
internal fun List<Ink>.drawn(values: List<String>, pen: Pen): List<Ink> =
    if (values.first() == UNDO) dropLast(1) else added(values, pen)

private fun List<Ink>.added(values: List<String>, pen: Pen): List<Ink> {
    val points = values.getOrNull(1)?.split(' ')?.mapNotNull { it.toIntOrNull()?.coerceIn(0, SIDE) }.orEmpty()
    val tooMany = sumOf { it.points.size } + points.size > MAX_POINTS * 2
    val continued = values.getOrNull(2) == "more" && isNotEmpty()
    val unfit = points.size < 2 || points.size % 2 != 0 || tooMany || (!continued && size >= pen.lines)
    return when {
        unfit -> this
        continued -> dropLast(1) + last().copy(points = last().points + points)
        else -> this + Ink(points, pen.ink ?: (values.getOrNull(3)?.toIntOrNull() ?: 0).mod(INK_COUNT))
    }
}
