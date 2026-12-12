package hu.partygames.games.online

import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.LocalGameSession
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.games.online.table.EmojiNet
import hu.partygames.games.online.table.NightRules
import hu.partygames.games.online.table.OneNight
import hu.partygames.games.online.table.TableAction
import hu.partygames.games.online.table.TableGame
import hu.partygames.games.online.table.Task
import hu.partygames.games.online.table.TenBut
import hu.partygames.games.online.table.TenRules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PhaseThreeCTest {
    private val players = listOf("a", "b", "c").map { Player(PlayerId(it), it, Language.EN) }

    private fun <D : Any> start(game: TableGame<D>, rules: Map<String, Int> = emptyMap()) =
        LocalGameSession(game, players, PartyProfile(), ruleOverrides = rules, seed = 5, clock = { 10_000L })

    private fun card(id: String, text: String) = Card(id, LocalizedText(text, text))

    @Test
    fun aNarratedNightCallsTheRolesOneByOne() {
        val game = start(OneNight(), mapOf(NightRules.NARRATED to 1))
        players.forEach { game.send(TableAction.Send(it.id, listOf("0"))) }
        var calls = 0
        while (game.view.value.step.contains("wake:")) {
            calls++
            val view = game.view.value
            if (view.expected.isEmpty()) {
                assertTrue(view.pause != null, "an absent role moves on by itself")
                game.send(TableAction.Next)
            } else {
                view.expected.forEach { player ->
                    val task = game.viewFor(player).task as Task.Pick
                    game.send(TableAction.Send(player, List(task.count) { "$it" }))
                }
            }
        }
        // Three players play with two wolves, the seer, the robber, the troublemaker and a villager.
        assertEquals(4, calls)
        assertTrue(game.view.value.step.endsWith("talk"))
    }

    @Test
    fun theFinalOfTenButCrownsOneCatch() {
        val game = start(TenBut(listOf(card("i", "idea"))), mapOf(TenRules.FINAL to 1, "rounds" to 5))
        repeat(200) {
            val view = game.view.value
            if (view.finished) return@repeat
            if (view.expected.isEmpty()) {
                game.send(TableAction.Next)
            } else {
                view.expected.forEach { player ->
                    val task = game.viewFor(player).task
                    val value = when (task) {
                        is Task.Write -> "but"
                        is Task.Rate -> "${task.min}"
                        else -> "0"
                    }
                    game.send(TableAction.Send(player, listOf(value)))
                }
            }
        }
        assertTrue(game.view.value.finished)
    }

    @Test
    fun anEmojiPuzzleScoresTheGuesserAndTheAuthor() {
        val cards = (1..3).map { card("e$it", "x|Title$it") }
        val game = start(EmojiNet(cards))
        players.forEach { game.send(TableAction.Send(it.id, listOf("🦁"))) }
        val guessers = game.view.value.expected.toList()
        val author = players.map { it.id }.single { it !in guessers }
        game.send(TableAction.Send(guessers[0], listOf("Title1")))
        game.send(TableAction.Send(guessers[1], listOf("nothing")))
        val scores = game.view.value.scores
        assertTrue((scores[author] ?: 0) <= 1)
        assertEquals(scores[guessers[0]] ?: 0, scores[author] ?: 0)
    }
}
