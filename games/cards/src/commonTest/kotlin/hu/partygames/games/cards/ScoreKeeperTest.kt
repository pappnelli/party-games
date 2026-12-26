package hu.partygames.games.cards

import hu.partygames.core.engine.LocalGameSession
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScoreKeeperTest {
    private val players = listOf("a", "b", "c", "d").map { Player(PlayerId(it), it, Language.EN) }

    private fun keeper(book: Rulebook) = LocalGameSession(ScoreKeeper(book), players, PartyProfile(), seed = 1)

    @Test
    fun canastaIsPlayedInPairsUpToTheTarget() {
        val session = keeper(Canasta)
        assertEquals(listOf("a & c", "b & d"), session.view.value.sides.indices.map { session.view.value.sideName(it) })
        session.send(ScoreAction.Enter(listOf(5100, -40)))
        assertTrue(session.view.value.over)
        session.send(ScoreAction.End)
        assertEquals(setOf(PlayerId("a"), PlayerId("c")), session.view.value.scores.keys)
    }

    @Test
    fun inRummyTheLowestLeadsAndARoundCanBeTakenBack() {
        val session = keeper(Rummy)
        session.send(ScoreAction.Enter(listOf(10, 0, 25, 40)))
        assertEquals(listOf(1), session.view.value.leaders)
        assertEquals(PlayerId("b"), session.view.value.dealer.id)
        session.send(ScoreAction.Enter(listOf(1, 2)))
        assertEquals(1, session.view.value.rounds.size, "a row of the wrong length is ignored")
        session.send(ScoreAction.Undo)
        session.send(ScoreAction.Redo)
        session.send(ScoreAction.Undo)
        assertTrue(session.view.value.rounds.isEmpty())
        assertFalse(session.view.value.over)
    }
}
