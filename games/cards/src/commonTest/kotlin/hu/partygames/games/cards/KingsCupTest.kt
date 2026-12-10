package hu.partygames.games.cards

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KingsCupTest {
    @Test
    fun houseRulesReplaceTheDefaultsOfARank() {
        val everyRank = (1..13).associate { KingsCupRules.key(it) to CardRuleType.EVERYONE_DRINKS.ordinal }
        val game = session(KingsCup(), rules = everyRank, texts = mapOf(KingsCupRules.key(12) to "Only rhymes!"))
        assertEquals("Only rhymes!", game.view.value.texts[12])

        game.send(KingsCupAction.Draw)
        game.send(KingsCupAction.Next)
        assertEquals(players.associate { it.id to 2 }, game.scoreboard.value.sips)
    }

    @Test
    fun theFourthKingEndsTheGame() {
        val game = session(KingsCup())
        while (!game.view.value.finished) {
            game.send(KingsCupAction.Draw)
            game.send(KingsCupAction.Next)
        }
        assertEquals(4, game.view.value.kings)
        assertTrue(game.view.value.cardsLeft >= 0)
    }

    @Test
    fun randomPlayAlwaysEnds() {
        playRandomly(
            KingsCup(),
            players.map { KingsCupAction.Toggle(it.id) } + KingsCupAction.Draw + KingsCupAction.Next +
                KingsCupAction.AddRule("x"),
        )
    }
}
