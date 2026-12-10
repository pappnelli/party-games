package hu.partygames.games.quick

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val bombCards = cards(10, "category") + cards(10, "syllable")

class QuickGamesTest {
    @Test
    fun whoeverHoldsTheBombDrinks() {
        val game = session(Bomb(bombCards), rules = mapOf(BombRules.FUSE to 0))
        game.send(BombAction.Light)
        assertTrue(game.view.value.fuseMillis in 10_000L..30_000L)
        game.send(BombAction.Pass)
        val holder = game.view.value.holder.id
        game.send(BombAction.Explode)
        assertEquals(mapOf(holder to 3), game.scoreboard.value.sips)
    }

    @Test
    fun lastPlayerStandingWinsTheCategory() {
        val game = session(Categories(cards(10)))
        game.send(CategoriesAction.Start)
        repeat(players.size - 1) { game.send(CategoriesAction.Out) }
        assertEquals(CategoriesPhase.ROUND_OVER, game.view.value.phase)
        assertEquals(mapOf(game.view.value.current.id to 1), game.view.value.scores)
    }

    @Test
    fun randomPlayAlwaysEnds() {
        playRandomly(
            Bomb(bombCards),
            listOf(BombAction.Light, BombAction.Pass, BombAction.Explode, BombAction.Next),
        )
        playRandomly(
            FiveSeconds(cards(5)),
            listOf(FiveAction.Start, FiveAction.TimeUp, FiveAction.Judge(true), FiveAction.Judge(false)),
        )
        playRandomly(
            Categories(cards(10)),
            listOf(CategoriesAction.Start, CategoriesAction.Said, CategoriesAction.Out, CategoriesAction.Next),
        )
        playRandomly(
            HeadsUp(cards(5)),
            listOf(
                HeadsUpAction.Start,
                HeadsUpAction.Correct,
                HeadsUpAction.Pass,
                HeadsUpAction.TimeUp,
                HeadsUpAction.Next,
            ),
        )
    }
}
