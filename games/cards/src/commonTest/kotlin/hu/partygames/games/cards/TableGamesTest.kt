package hu.partygames.games.cards

import kotlin.test.Test

private val ids = players.map { it.id }

class TableGamesTest {
    @Test
    fun randomPlayAlwaysEnds() {
        playRandomly(Bus(), BusGuess.entries.map { BusAction.Guess(it) } + BusAction.Next + BusAction.Toggle(ids[0]))
        playRandomly(
            HorseRace(),
            (0..3).map { RaceAction.Place(it, 2) } + RaceAction.Draw + RaceAction.Next,
        )
    }
}
