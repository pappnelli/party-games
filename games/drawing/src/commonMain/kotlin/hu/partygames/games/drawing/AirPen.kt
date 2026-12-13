package hu.partygames.games.drawing

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * A hand seen by a camera: the spot between thumb and forefinger, as fractions of the square picture
 * (mirrored, as in a mirror), and whether the two are pinched together.
 */
data class AirPoint(val x: Float, val y: Float, val drawing: Boolean)

/** The sheet's side, as in the drawing games. */
const val SHEET = 1000

/** A camera sees less well near its edges, so the middle of the picture already reaches the whole sheet. */
private const val REACH = 1.2f

/** How much of each new position counts; the rest is the previous one, against the hand's trembling. */
private const val FOLLOW = 0.6f

/** Points closer than this add nothing but traffic. */
private const val MIN_STEP = 6

/** A hand is often lost for a frame or two; only after this many is the pen lifted. */
private const val LOST_FRAMES = 4

/**
 * Turns what the camera sees of a hand into lines: [move] is fed every frame and reports the line,
 * in pieces if it grows long, the later ones flagged as continuing.
 */
class AirPen {
    /** The part of the line not yet handed over. */
    val current: List<Point> get() = line

    private val line = mutableListOf<Point>()

    /** Where the finger is, and whether it is drawing. */
    var cursor: Pair<Point, Boolean>? = null
        private set

    private var smooth: Pair<Float, Float>? = null
    private var continuing = false
    private var lost = 0

    fun move(hand: AirPoint?, chunk: Int, emit: (List<Point>, Boolean) -> Unit) {
        if (hand == null) {
            if (++lost >= LOST_FRAMES) {
                lift(emit)
                cursor = null
                smooth = null
            }
            return
        }
        lost = 0
        val at = smoothed(hand)
        cursor = at to hand.drawing
        if (hand.drawing) draw(at, chunk, emit) else lift(emit)
    }

    private fun smoothed(hand: AirPoint): Point {
        fun wide(value: Float) = ((value - HALF) * REACH + HALF).coerceIn(0f, 1f) * SHEET
        val x = wide(hand.x)
        val y = wide(hand.y)
        val next = smooth?.let { (lastX, lastY) ->
            lastX + (x - lastX) * FOLLOW to lastY + (y - lastY) * FOLLOW
        } ?: (x to y)
        smooth = next
        return Point(next.first.roundToInt(), next.second.roundToInt())
    }

    private fun draw(at: Point, chunk: Int, emit: (List<Point>, Boolean) -> Unit) {
        val last = line.lastOrNull()
        if (last == null || abs(at.x - last.x) + abs(at.y - last.y) >= MIN_STEP) line.add(at)
        if (line.size >= chunk) {
            emit(line.toList(), continuing)
            continuing = true
            line.clear()
            // The next piece starts where this one ended.
            line.add(at)
        }
    }

    private fun lift(emit: (List<Point>, Boolean) -> Unit) {
        // A single point is a flicker of the fingers, not a line; a continuation of one point adds nothing.
        if (line.size > 1) emit(line.toList(), continuing)
        line.clear()
        continuing = false
    }

    private companion object {
        const val HALF = 0.5f
    }
}
