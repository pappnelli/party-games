package hu.partygames.games.online

import hu.partygames.core.engine.LocalGameSession
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.games.online.table.NightRules
import hu.partygames.games.online.table.OneNight
import hu.partygames.games.online.table.QuestRules
import hu.partygames.games.online.table.TableAction
import hu.partygames.games.online.table.TableGame
import hu.partygames.games.online.table.Task
import hu.partygames.games.online.table.TraitorsQuest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExtraRolesTest {
    private fun players(count: Int) = List(count) { Player(PlayerId("p$it"), "p$it", Language.EN) }

    private fun <D : Any> start(game: TableGame<D>, count: Int, rules: Map<String, Int>) =
        LocalGameSession(game, players(count), PartyProfile(), ruleOverrides = rules, seed = 7, clock = { 10_000L })

    @Test
    fun aNarratedNightAlsoCallsTheMasons() {
        val game = start(OneNight(), 3, mapOf(NightRules.NARRATED to 1, NightRules.EXTRAS to 1))
        players(3).forEach { game.send(TableAction.Send(it.id, listOf("0"))) }
        val calls = mutableListOf<String>()
        while (game.view.value.step.contains("wake:")) {
            val view = game.view.value
            calls += view.title!!.en
            if (view.expected.isEmpty()) {
                game.send(TableAction.Next)
            } else {
                view.expected.forEach { player ->
                    val task = game.viewFor(player).task as Task.Pick
                    game.send(TableAction.Send(player, List(task.count) { "$it" }))
                }
            }
        }
        assertTrue(calls.any { "Masons" in it }, "$calls")
        assertTrue(game.view.value.step.endsWith("talk"))
    }

    /** Plays a quest game where every team goes and succeeds, up to the assassin. */
    private fun loyalRun(seerIsNamed: Boolean): List<String> {
        val everyone = players(5).map { it.id }
        val game = start(TraitorsQuest(), 5, mapOf(QuestRules.SEER to 1))
        val secrets = everyone.associateWith { id -> game.viewFor(id).secret.joinToString { it.en } }
        val seer = everyone.single { "You are the Seer" in secrets.getValue(it) }
        val loyal = everyone.filterNot { "You are a traitor" in secrets.getValue(it) }
        repeat(100) {
            val view = game.view.value
            if (view.finished || view.step.endsWith("end")) return view.title.let { listOf(it!!.en) }
            if (view.expected.isEmpty()) {
                game.send(TableAction.Next)
            } else {
                view.expected.forEach { player ->
                    val task = game.viewFor(player).task as Task.Pick
                    val values = if (view.step.endsWith("assassin")) {
                        val others = loyal.filter { it != seer }.first()
                        listOf("${loyal.indexOf(if (seerIsNamed) seer else others)}")
                    } else {
                        List(task.count) { "$it" }
                    }
                    game.send(TableAction.Send(player, values))
                }
            }
        }
        return emptyList()
    }

    @Test
    fun namingTheSeerStealsTheWin() {
        assertEquals(listOf("The traitors win!"), loyalRun(seerIsNamed = true))
        assertEquals(listOf("The loyal crew wins!"), loyalRun(seerIsNamed = false))
    }
}
