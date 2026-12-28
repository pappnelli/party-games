package hu.partygames.games.quick

import kotlin.test.Test
import kotlin.test.assertEquals

private val ids = players.map { it.id }

class MoreQuickGamesTest {
    @Test
    fun tappingBeforeTheSignalIsAFalseStart() {
        val game = session(FastestHand())
        game.send(FastestAction.Arm)
        game.send(FastestAction.Tap(ids[1]))
        assertEquals(ids[1], game.view.value.falseStart?.id)
        assertEquals(null, game.view.value.winner)
    }

    @Test
    fun onlyTheLastPictureTurnsTheLightGreen() {
        val game = session(FastestHand())
        repeat(40) {
            if (game.view.value.finished) return
            game.send(FastestAction.Arm)
            val pictures = game.view.value.signal!!.pictures
            repeat(maxOf(pictures.lastIndex, 1)) {
                assertEquals(FastestPhase.WAIT, game.view.value.phase)
                game.send(FastestAction.Go)
            }
            assertEquals(FastestPhase.GO, game.view.value.phase)
            assertEquals(pictures.lastOrNull(), game.view.value.picture)
            game.send(FastestAction.Tap(ids[0]))
            game.send(FastestAction.Next)
        }
    }

    @Test
    fun randomPlayAlwaysEnds() {
        playRandomly(
            FastestHand(),
            ids.map { FastestAction.Tap(it) } + FastestAction.Arm + FastestAction.Go + FastestAction.Next,
        )
        playRandomly(
            Riddle("hum", cards(20), hasPerformer = true),
            ids.map { RiddleAction.Solved(it) } + RiddleAction.Show + RiddleAction.Solve + RiddleAction.Solved(null),
        )
    }
}
