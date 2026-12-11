package hu.partygames.games.writing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val ids = players.map { it.id }

class WritingGamesTest {
    @Test
    fun entriesStayHiddenUntilEveryoneHasWritten() {
        val game = session(WritingGame("who-said-it", cards(3), lines = 1))
        players.forEachIndexed { index, player ->
            assertTrue(game.view.value.entries.isEmpty())
            game.send(WritingAction.Start)
            game.send(WritingAction.Submit(listOf("line $index of ${player.name}")))
        }
        assertEquals(players.size, game.view.value.entries.size)
    }

    @Test
    fun anUnguessedAuthorGetsTwoPoints() {
        val game = session(WritingGame("who-said-it", cards(3), lines = 1))
        repeat(players.size) {
            game.send(WritingAction.Start)
            game.send(WritingAction.Submit(listOf("x")))
        }
        val author = game.view.value.entry!!.author
        game.send(WritingAction.Reveal)
        game.send(WritingAction.Next)
        assertEquals(2, game.view.value.scores[author])
    }

    @Test
    fun randomPlayAlwaysEnds() {
        playRandomly(
            WritingGame("two-truths", cards(3), lines = 3),
            ids.map { WritingAction.Toggle(it) } + WritingAction.Start + WritingAction.Submit(listOf("a", "b", "c")) +
                WritingAction.Submit(listOf("a")) + WritingAction.Reveal + WritingAction.Next,
        )
        playRandomly(
            WouldYouRather(cards(20) { "a|b" }),
            listOf(RatherAction.Start, RatherAction.Choose(true), RatherAction.Choose(false), RatherAction.Next),
        )
    }
}
