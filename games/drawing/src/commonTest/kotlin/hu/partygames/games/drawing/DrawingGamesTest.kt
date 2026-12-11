package hu.partygames.games.drawing

import kotlin.test.Test
import kotlin.test.assertEquals

private val ids = players.map { it.id }
private val line = Stroke(listOf(Point(0, 0), Point(10, 10)))

class DrawingGamesTest {
    @Test
    fun theLineLimitIsEnforced() {
        val game = session(Sketch(cards(10), teams = false), mapOf(SketchRules.LINES to 3))
        game.send(SketchAction.Show)
        game.send(SketchAction.Start)
        repeat(6) { game.send(SketchAction.Draw(line)) }
        assertEquals(3, game.view.value.strokes.size)
    }

    @Test
    fun randomPlayAlwaysEnds() {
        listOf(true, false).forEach { teams ->
            playRandomly(
                Sketch(cards(10), teams),
                ids.map { SketchAction.Guessed(it) } + SketchAction.Show + SketchAction.Start +
                    SketchAction.Draw(line) + SketchAction.TimeUp + SketchAction.Guessed(null),
            )
        }
        playRandomly(
            FakeArtist(cards(10) { "a: b" }),
            ids.map { FakeArtistAction.Accuse(it) } + FakeArtistAction.Peek + FakeArtistAction.Hide +
                FakeArtistAction.Draw(line) + FakeArtistAction.Guess(true) + FakeArtistAction.Guess(false) +
                FakeArtistAction.Next,
        )
    }
}
