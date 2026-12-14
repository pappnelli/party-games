package hu.partygames.games.online

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.LocalGameSession
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.games.online.table.BoardCode
import hu.partygames.games.online.table.BoardRules
import hu.partygames.games.online.table.Field
import hu.partygames.games.online.table.FieldKind
import hu.partygames.games.online.table.MiniGame
import hu.partygames.games.online.table.PartyBoard
import hu.partygames.games.online.table.ReflexNet
import hu.partygames.games.online.table.TableAction
import hu.partygames.games.online.table.miniGames
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PartyBoardTest {
    private val players = listOf("a", "b").map { Player(PlayerId(it), it, Language.EN) }

    // Without cards only the games that need none can start.
    private fun board(fields: List<Field>, minis: List<MiniGame> = miniGames { emptyList() }) = LocalGameSession(
        PartyBoard(emptyList(), minis),
        players,
        PartyProfile(),
        ruleTexts = mapOf(BoardRules.BOARD to BoardCode.encode(fields)),
        seed = 3,
    )

    @Test
    fun anOwnBoardSurvivesBeingWrittenDown() {
        val fields = listOf(Field(FieldKind.DRINK, 3), Field(FieldKind.TASK, words = "Dance; now: go"))
        val read = BoardCode.decode(BoardCode.encode(fields))
        assertEquals(listOf(FieldKind.DRINK, FieldKind.TASK), read.map { it.kind })
        assertEquals(3, read.first().amount)
        assertEquals("Dance, now: go", read.last().words)
        assertTrue(BoardCode.decode("nonsense;;:").isEmpty())
    }

    @Test
    fun theOwnBoardIsPlayedAndOnlyTheCurrentPlayerRolls() {
        val session = board(List(10) { Field(FieldKind.REST) })
        assertEquals(12, session.view.value.track.size)
        val first = session.view.value.expected.single()
        val other = players.first { it.id != first }.id
        session.send(TableAction.Send(other, listOf("0")))
        assertEquals(first, session.view.value.expected.single())
        session.send(TableAction.Send(first, listOf("0")))
        assertEquals(other, session.view.value.expected.single())
    }

    @Test
    fun theHostCanEndInTheMiddleOfAMiniGame() {
        val cardless = MiniGame("fastest-hand", LocalizedText("Gyorsabb kéz", "Fastest Hand")) { ReflexNet() }
        val session = board(List(12) { Field(FieldKind.GAME) }, listOf(cardless))
        session.send(TableAction.Close)
        session.send(TableAction.Next)
        assertTrue(session.view.value.step.startsWith("m"), session.view.value.step)
        session.send(TableAction.End)
        assertTrue(session.view.value.finished)
    }

    @Test
    fun reachingTheEndWins() {
        val session = board(listOf(Field(FieldKind.REST)))
        var rolls = 0
        while (session.view.value.expected.isNotEmpty() && rolls++ < 20) {
            session.send(TableAction.Close)
        }
        session.send(TableAction.Next)
        assertTrue(session.view.value.finished)
        assertEquals(1, session.view.value.scores.size)
    }
}
