package hu.partygames.games.online

import hu.partygames.core.engine.LocalGameSession
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.games.cards.PlayingCard
import hu.partygames.games.online.table.Makao
import hu.partygames.games.online.table.President
import hu.partygames.games.online.table.TableAction
import hu.partygames.games.online.table.TableView
import hu.partygames.games.online.table.ThirtyOne
import hu.partygames.games.online.table.presidentRank
import hu.partygames.games.online.table.thirtyOneScore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CardTableTest {
    private val players = listOf("a", "b", "c").map { Player(PlayerId(it), it, Language.EN) }

    @Test
    fun thirtyOneCountsTheBestSuit() {
        val ace = PlayingCard(1, 0)
        assertEquals(31, thirtyOneScore(listOf(ace, PlayingCard(13, 0), PlayingCard(10, 0))))
        assertEquals(11, thirtyOneScore(listOf(ace, PlayingCard(13, 1), PlayingCard(9, 2))))
        assertEquals(17, thirtyOneScore(listOf(PlayingCard(8, 3), PlayingCard(9, 3), ace)))
    }

    @Test
    fun inPresidentTwoBeatsTheAce() {
        assertTrue(presidentRank(PlayingCard(2, 0)) > presidentRank(PlayingCard(1, 0)))
        assertTrue(presidentRank(PlayingCard(1, 0)) > presidentRank(PlayingCard(13, 0)))
    }

    @Test
    fun aHandIsSeenOnlyByItsOwnerAndPlayedOnlyInTurn() {
        listOf(ThirtyOne(), Makao(), President()).forEach { game ->
            val session = LocalGameSession(game, players, PartyProfile(), seed = 4, clock = { 1000L })
            val shared: TableView = session.view.value
            assertTrue(shared.hand.isEmpty(), "${game.meta.id} shows a hand on the big screen")
            players.filter { it.id !in shared.expected }.forEach { waiting ->
                val own = session.viewFor(waiting.id)
                assertTrue(own.hand.isNotEmpty())
                assertTrue(own.hand.none { it.move != null }, "${game.meta.id}: a move out of turn")
            }
        }
    }

    @Test
    fun aMoveThatIsNotOfferedIsIgnored() {
        val session = LocalGameSession(Makao(), players, PartyProfile(), seed = 4, clock = { 1000L })
        val player = session.view.value.expected.single()
        val before = session.viewFor(player)
        session.send(TableAction.Send(player, listOf("c99")))
        session.send(TableAction.Send(players.first { it.id != player }.id, listOf("a0")))
        assertEquals(before, session.viewFor(player))
    }
}
