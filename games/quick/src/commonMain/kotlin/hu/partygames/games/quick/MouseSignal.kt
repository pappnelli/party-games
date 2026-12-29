package hu.partygames.games.quick

import hu.partygames.core.content.LocalizedText
import kotlin.random.Random

private const val PLACES = 5

/** The blind alley the mouse may stray into from a place of the maze. */
private val Alleys = mapOf(2 to -3, 3 to -1, 4 to -2)

/** The mouse comes through the maze one place a picture. */
internal fun mouse(count: Int, random: Random): Signal {
    // One place closer a picture, with a stray into a blind alley now and then.
    val start = minOf(count, PLACES) - 1
    val way = (start downTo 0).flatMap { place ->
        listOfNotNull(place, Alleys[place]?.takeIf { random.nextBoolean() })
    }
    val task = LocalizedText("Csapj le, amikor az egér a sajthoz ér!", "Strike when the mouse reaches the cheese!")
    return Signal(SignalKind.MOUSE, task, way.map { Stimulus(LocalizedText("", ""), mouse = it) })
}
