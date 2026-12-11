package hu.partygames.games.online

import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.LocalGameSession
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PromptGameTest {
    private val players = listOf("a", "b", "c").map { Player(PlayerId(it), it, Language.EN) }
    private val a = players[0].id
    private val b = players[1].id
    private val c = players[2].id
    private val cards = listOf(Card("x", LocalizedText("Kérdés?|titok", "Question?|secret")))

    private fun start(mode: PromptMode) =
        LocalGameSession(PromptGame("p", mode, cards), players, PartyProfile(), seed = 1)

    private fun LocalGameSession<PromptState, PromptAction, PromptView>.option(text: String) =
        view.value.options.indexOfFirst { it.text.en == text }

    @Test
    fun nothingGivesAwayTheBluffBeforeTheReveal() {
        val game = start(PromptMode.BLUFF)
        game.send(PromptAction.Answer(a, "lie one"))
        game.send(PromptAction.Answer(b, "lie two"))
        game.send(PromptAction.Answer(c, "lie three"))

        val shown = game.viewFor(a)
        assertEquals(PromptPhase.VOTE, shown.phase)
        assertEquals(4, shown.options.size)
        assertEquals("Question?", shown.prompt.en)
        assertTrue(shown.options.none { it.truth || it.authors.isNotEmpty() })
        assertEquals(listOf("lie one"), shown.options.filter { it.mine }.map { it.text.en })
    }

    @Test
    fun truthAndFoolingBothScore() {
        val game = start(PromptMode.BLUFF)
        game.send(PromptAction.Answer(a, "lie one"))
        game.send(PromptAction.Answer(b, "lie two"))
        game.send(PromptAction.Answer(c, "lie three"))
        game.send(PromptAction.Vote(a, game.option("secret")))
        game.send(PromptAction.Vote(b, game.option("lie one")))
        game.send(PromptAction.Vote(c, game.option("lie one")))

        assertEquals(PromptPhase.REVEAL, game.view.value.phase)
        assertEquals(mapOf(a to 4), game.view.value.scores)
        assertEquals(setOf(b, c), game.scoreboard.value.sips.keys)
    }

    @Test
    fun nobodyVotesForTheirOwnAnswer() {
        val game = start(PromptMode.PUNCHLINE)
        players.forEach { game.send(PromptAction.Answer(it.id, "joke ${it.name}")) }
        game.send(PromptAction.Vote(a, game.option("joke a")))
        assertTrue(game.view.value.voted.isEmpty())
    }

    @Test
    fun theHerdScoresAndTheOddOneDrinks() {
        val game = start(PromptMode.HERD)
        game.send(PromptAction.Answer(a, "Apple!"))
        game.send(PromptAction.Answer(b, "apple"))
        game.send(PromptAction.Answer(c, "pear"))

        assertEquals(PromptPhase.REVEAL, game.view.value.phase)
        assertEquals(mapOf(a to 1, b to 1), game.view.value.scores)
        assertEquals(setOf(c), game.scoreboard.value.sips.keys)
    }

    @Test
    fun theHostCanMoveOnAndTheGameEnds() {
        val game = start(PromptMode.PUNCHLINE)
        game.send(PromptAction.Answer(a, "only one"))
        game.send(PromptAction.Close)
        game.send(PromptAction.Close)
        game.send(PromptAction.Next)
        assertTrue(game.view.value.finished)
    }
}
