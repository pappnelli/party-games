package hu.partygames.games.drawing

/** A point on the canvas, in thousandths of its size, so drawings look the same on every screen. */
data class Point(val x: Int, val y: Int)

/** One line drawn without lifting the finger. */
data class Stroke(val points: List<Point>, val color: Int = 0)
