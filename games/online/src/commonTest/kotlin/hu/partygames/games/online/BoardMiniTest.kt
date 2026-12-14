package hu.partygames.games.online

import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.LocalGameSession
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.games.online.table.BOOM
import hu.partygames.games.online.table.BombNet
import hu.partygames.games.online.table.PunchlineMini
import hu.partygames.games.online.table.TableAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardMiniTest {
    private val players = listOf("a", "b", "c").map { Player(PlayerId(it), it, Language.EN) }
    private val ids = players.map { it.id }
    private var time = 10_000L

    private fun card(id: String, tags: List<String> = emptyList()) = Card(id, LocalizedText(id, id), tags = tags)

    @Test
    fun theBombOnlyGoesOffWhenItsFuseHasBurnt() {
        val game = LocalGameSession(
            BombNet(listOf(card("fruit", listOf("category")))),
            players,
            PartyProfile(),
            seed = 3,
            clock = { time },
        )
        val first = game.view.value.expected.single()
        game.send(TableAction.Send(first, listOf("0")))
        val fuse = assertNotNull(game.viewFor(first).fuseAt)
        assertNull(game.view.value.fuseAt, "the shared screen must not know the fuse")

        // Too early: nothing happens.
        game.send(TableAction.Send(first, listOf(BOOM)))
        assertEquals(setOf(first), game.view.value.expected)
        game.send(TableAction.Send(first, listOf("0")))
        val second = game.view.value.expected.single()
        assertTrue(second != first)

        time = fuse
        game.send(TableAction.Send(second, listOf(BOOM)))
        assertTrue(game.view.value.step.endsWith("boom"))
        assertEquals(ids.toSet() - second, game.view.value.scores.keys)
    }

    @Test
    fun theFavouritePunchlineWinsTheRound() {
        val game = LocalGameSession(PunchlineMini(listOf(card("line"))), players, PartyProfile(), seed = 3)
        ids.forEach { game.send(TableAction.Send(it, listOf("joke of ${it.value}"))) }
        ids.forEach { voter ->
            val options = (game.viewFor(voter).task as hu.partygames.games.online.table.Task.Pick).options
            val wanted = if (voter == ids[0]) "joke of b" else "joke of a"
            game.send(TableAction.Send(voter, listOf("${options.indexOfFirst { it.en == wanted }}")))
        }
        assertEquals(mapOf(ids[0] to 2, ids[1] to 1), game.view.value.scores)
        game.send(TableAction.Next)
        assertTrue(game.view.value.finished)
    }
}
