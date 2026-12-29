package hu.partygames.games.quick

import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSet
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.model.PartyProfile
import kotlin.random.Random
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
    fun inARaceTheFirstSingerScores() {
        val game = FiveSeconds(cards(20), id = "song-association", canRace = true)
        val rules = RuleSet(
            mapOf(
                FiveSecondsRules.MODE to FiveSecondsRules.RACE,
                FiveSecondsRules.SECONDS to 20,
                FiveSecondsRules.ROUNDS to 1,
            ),
        )
        val context = ReduceContext(Random(1), 0)
        val start = game.setup(SetupContext(players, PartyProfile(), rules, Random(1), 0))
        val running = game.reduce(start, FiveAction.Start, context).state

        val after = game.reduce(running, FiveAction.Win(players[1].id), context).state

        assertEquals(mapOf(players[1].id to 1), after.scores)
        assertEquals(1, after.turn)
    }

    @Test
    fun onlyThePictureThatFitsTurnsTheLightGreen() {
        val game = session(FastestHand())
        repeat(40) {
            if (game.view.value.finished) return
            game.send(FastestAction.Arm)
            val signal = game.view.value.signal!!
            // Plain red and green has no pictures, and one step brings the green.
            repeat(if (signal.pictures.isEmpty()) 1 else signal.fits) {
                assertEquals(FastestPhase.WAIT, game.view.value.phase)
                game.send(FastestAction.Go)
            }
            assertEquals(FastestPhase.GO, game.view.value.phase)
            assertEquals(signal.pictures.getOrNull(signal.fits), game.view.value.picture)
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
