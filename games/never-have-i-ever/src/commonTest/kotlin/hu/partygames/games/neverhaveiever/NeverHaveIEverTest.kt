package hu.partygames.games.neverhaveiever

import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.LocalGameSession
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NeverHaveIEverTest {
    private val players = listOf(
        Player(PlayerId("1"), "Anna", Language.HU),
        Player(PlayerId("2"), "Bob", Language.EN),
        Player(PlayerId("3"), "Csaba", Language.HU),
    )
    private val deck = (1..30).map { Card("c$it", LocalizedText("hu $it", "en $it"), spice = it % 4) }

    private fun session(
        profile: PartyProfile = PartyProfile(drinking = 2, spice = 3),
        rules: Map<String, Int> = mapOf(NhieRules.ROUNDS to 10),
        seed: Long = 1,
    ) = LocalGameSession(NeverHaveIEver(deck), players, profile, rules, seed = seed)

    @Test
    fun confessingPlayersDrinkAndTheReaderRotates() {
        val game = session(rules = mapOf(NhieRules.WEIGHT to 2))
        game.send(NhieAction.ToggleConfessed(players[1].id))
        game.send(NhieAction.FinishRound)

        assertEquals(mapOf(players[1].id to 2), game.scoreboard.value.sips)
        assertEquals(players[1], game.view.value.reader)
        assertEquals(2, game.view.value.round)
        assertTrue(game.view.value.confessed.isEmpty())
    }

    @Test
    fun togglingTwiceUndoesTheConfession() {
        val game = session()
        repeat(2) { game.send(NhieAction.ToggleConfessed(players[0].id)) }
        game.send(NhieAction.FinishRound)
        assertTrue(game.scoreboard.value.sips.isEmpty())
    }

    @Test
    fun skippingCostsNothingAndKeepsTheRound() {
        val game = session()
        val first = game.view.value.statement
        game.send(NhieAction.SkipCard)
        assertEquals(1, game.view.value.round)
        assertTrue(game.view.value.statement != first)
    }

    @Test
    fun gameEndsAfterTheChosenNumberOfRounds() {
        val game = session()
        repeat(10) { game.send(NhieAction.FinishRound) }
        assertTrue(game.view.value.finished)
    }

    @Test
    fun cardsSpicierThanTheProfileNeverAppear() {
        val game = session(profile = PartyProfile(spice = 0), rules = mapOf(NhieRules.ROUNDS to 40))
        val mild = deck.filter { it.spice == 0 }.map { it.text }.toSet()
        while (!game.view.value.finished) {
            assertTrue(game.view.value.statement in mild)
            game.send(NhieAction.FinishRound)
        }
    }

    @Test
    fun seedAndActionsReplayTheSameGame() {
        val random = Random(99)
        val original = session(seed = 7)
        repeat(50) {
            val action = when (random.nextInt(3)) {
                0 -> NhieAction.ToggleConfessed(players.random(random).id)
                1 -> NhieAction.SkipCard
                else -> NhieAction.FinishRound
            }
            original.send(action)
        }

        val replay = session(seed = 7)
        original.actionLog.forEach(replay::send)

        assertEquals(original.view.value, replay.view.value)
        assertEquals(original.scoreboard.value, replay.scoreboard.value)
    }
}
