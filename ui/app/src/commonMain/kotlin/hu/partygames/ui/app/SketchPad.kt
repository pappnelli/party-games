package hu.partygames.ui.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.partygames.games.drawing.Point
import hu.partygames.games.drawing.Stroke
import hu.partygames.games.online.table.INK_RGB
import hu.partygames.ui.designsystem.NightInks
import hu.partygames.ui.designsystem.Palette
import kotlin.math.abs

internal val Inks = INK_RGB.map { Color(0xFF000000 or it.toLong()) }

private const val OPAQUE_SIDE = 1000

/** Points closer to the previous one than this add nothing but traffic. */
private const val MIN_STEP = 6

/**
 * A sheet, white or with [night] dark with neon pens. With [onStroke] set, dragging a finger adds a line;
 * a line longer than [chunk] points is handed over in pieces, the later ones flagged as continuing.
 * [onLift] follows the last piece.
 */
@Composable
internal fun DrawingBoard(
    strokes: List<Stroke>,
    ink: Int = 0,
    maxSize: Dp = 520.dp,
    chunk: Int = Int.MAX_VALUE,
    onLift: () -> Unit = {},
    night: Boolean = false,
    onStroke: ((Stroke, Boolean) -> Unit)? = null,
) {
    val current = remember { mutableStateListOf<Point>() }
    val draw = rememberUpdatedState(onStroke)
    val lift = rememberUpdatedState(onLift)
    val colour = rememberUpdatedState(ink)
    val piece = rememberUpdatedState(chunk)
    val pens = if (night) NightInks else Inks
    val sheet = if (night) {
        Modifier.background(Palette.surf).border(1.5.dp, Palette.yellow.copy(alpha = 0.45f), shape)
    } else {
        Modifier.background(Palette.tx)
    }

    Canvas(
        Modifier.widthIn(max = maxSize).fillMaxWidth().aspectRatio(1f).clip(shape)
            .then(sheet)
            .pointerInput(Unit) {
                fun point(at: Offset) = Point(
                    (at.x * OPAQUE_SIDE / size.width).toInt().coerceIn(0, OPAQUE_SIDE),
                    (at.y * OPAQUE_SIDE / size.height).toInt().coerceIn(0, OPAQUE_SIDE),
                )
                awaitEachGesture {
                    val down = awaitFirstDown()
                    // Kept for the whole line: the first piece may already use up the last line allowed.
                    val emit = draw.value ?: return@awaitEachGesture
                    val done = lift.value
                    // Consuming the touch keeps the page from scrolling while drawing.
                    down.consume()
                    current.clear()
                    current.add(point(down.position))
                    var continuing = false
                    do {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                        val drawing = change != null && change.pressed
                        if (change != null && drawing) {
                            change.consume()
                            val next = point(change.position)
                            val last = current.last()
                            if (abs(next.x - last.x) + abs(next.y - last.y) >= MIN_STEP) current.add(next)
                            if (current.size >= piece.value) {
                                emit(Stroke(current.toList(), colour.value), continuing)
                                continuing = true
                                current.clear()
                                current.add(next)
                            }
                        }
                    } while (drawing)
                    if (current.size > 1 || !continuing) emit(Stroke(current.toList(), colour.value), continuing)
                    current.clear()
                    done()
                }
            },
    ) {
        if (night) dots()
        strokes.forEach { line(it.points, pens[it.color % pens.size]) }
        line(current, pens[ink % pens.size])
    }
}

private val shape = RoundedCornerShape(16.dp)

private const val DOTS = 18

/** The faint grid of the dark sheet. */
private fun DrawScope.dots() {
    val step = size.width / DOTS
    for (column in 1 until DOTS) {
        for (row in 1 until DOTS) {
            drawCircle(Palette.tx.copy(alpha = 0.12f), 1.dp.toPx(), Offset(column * step, row * step))
        }
    }
}

/** A line with a white edge, for drawing over a picture. */
internal fun DrawScope.airLine(points: List<Point>, color: Color) {
    line(points, Palette.tx, EDGE_WIDTH)
    line(points, color)
}

private const val EDGE_WIDTH = 1.8f

private fun DrawScope.line(points: List<Point>, color: Color, weight: Float = 1f) {
    fun offset(point: Point) = Offset(point.x * size.width / OPAQUE_SIDE, point.y * size.height / OPAQUE_SIDE)
    val width = size.width / 80 * weight
    if (points.size == 1) drawCircle(color, width / 2, offset(points.first()))
    points.zipWithNext { from, to -> drawLine(color, offset(from), offset(to), width, StrokeCap.Round) }
}
