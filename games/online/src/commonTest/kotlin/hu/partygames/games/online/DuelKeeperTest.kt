package hu.partygames.games.online

import hu.partygames.core.engine.LocalGameSession
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.games.online.table.DuelKeeper
import hu.partygames.games.online.table.DuelKeeperAction
import hu.partygames.games.online.table.DuelRole
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val PLAYERS = 5

class DuelKeeperTest {
    private fun players(count: Int) = (1..count).map { Player(PlayerId("p$it"), "P$it", Language.EN) }

    private fun session() = LocalGameSession(DuelKeeper(), players(PLAYERS), PartyProfile(), seed = 7)

    private fun LocalGameSession<*, DuelKeeperAction, *>.deal() = repeat(PLAYERS) {
        send(DuelKeeperAction.Peek)
        send(DuelKeeperAction.Hide)
    }

    @Test
    fun everybodySeesOnlyTheirOwnSideOneAfterTheOther() {
        val game = session()
        val seen = players(PLAYERS).map { player ->
            assertEquals(player.id, game.view.value.peeker?.id)
            assertNull(game.view.value.secret)
            game.send(DuelKeeperAction.Peek)
            val role = assertNotNull(game.view.value.secret)
            game.send(DuelKeeperAction.Hide)
            role
        }
        assertNull(game.view.value.peeker)
        assertEquals(1, seen.count { it == DuelRole.CAPTAIN })
        assertEquals(listOf(DuelRole.CAPTAIN), game.view.value.roles.filterNotNull())
    }

    @Test
    fun theFallOfTheCaptainEndsTheFight() {
        val game = session()
        game.deal()
        val seat = game.view.value.roles.indexOf(DuelRole.CAPTAIN)
        val captain = game.view.value.players[seat].id
        repeat(game.view.value.lives[seat]) { game.send(DuelKeeperAction.Hurt(captain)) }

        assertEquals(setOf(DuelRole.OUTLAW), game.view.value.winners)
        assertTrue(game.view.value.roles.none { it == null })
        game.send(DuelKeeperAction.End)
        assertEquals(2, game.view.value.scores.size)
    }

    @Test
    fun livesCannotBeChangedBeforeTheSidesAreDealt() {
        val game = session()
        val before = game.view.value.lives
        game.send(DuelKeeperAction.Hurt(players(PLAYERS).first().id))
        assertEquals(before, game.view.value.lives)
    }
}
