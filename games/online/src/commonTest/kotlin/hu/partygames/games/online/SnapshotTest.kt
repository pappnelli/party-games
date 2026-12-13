package hu.partygames.games.online

import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.LocalGameSession
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.games.online.table.PhotoChallenge
import hu.partygames.games.online.table.TableAction
import hu.partygames.games.online.table.TableView
import hu.partygames.games.online.table.Task
import hu.partygames.games.online.table.WhosePhoto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SnapshotTest {
    private val players = listOf("a", "b", "c").map { Player(PlayerId(it), it, Language.EN) }
    private val ids = players.map { it.id }

    private fun photo(name: String) = "/9j/$name"

    private val challenge = PhotoChallenge(
        List(3) { Card("p$it", LocalizedText("Fotó $it", "Photo $it"), spice = 0, intimacy = 0) },
    )

    @Test
    fun nobodyGuessesTheirOwnPictureAndThePicturesTravelInTheSharedView() {
        val session = LocalGameSession(WhosePhoto(), players, PartyProfile(), seed = 1, clock = { 0L })
        ids.forEach { session.send(TableAction.Send(it, listOf(photo("${it.value}1"), photo("${it.value}2")))) }

        val shared: TableView = session.view.value
        val shown = shared.photos.single()
        val owner = ids.single { shown.startsWith(photo(it.value)) }
        assertEquals(ids.toSet() - owner, shared.expected)
        assertNull(session.viewFor(owner).task)
        ids.forEach { assertTrue(session.viewFor(it).photos.isEmpty()) }
    }

    @Test
    fun somethingThatIsNotAPictureIsRefused() {
        val session = LocalGameSession(WhosePhoto(), players, PartyProfile(), seed = 1, clock = { 0L })
        session.send(TableAction.Send(ids.first(), listOf("<script>")))
        session.send(TableAction.Send(ids.first(), listOf(photo("x".repeat(200_000)))))
        assertTrue(session.view.value.done.isEmpty())
    }

    @Test
    fun votesGoToOtherPeoplesPicturesOnly() {
        val session = LocalGameSession(challenge, players, PartyProfile(), seed = 2, clock = { 0L })
        ids.forEach { session.send(TableAction.Send(it, listOf(photo(it.value)))) }
        val pictures = session.view.value.photos
        ids.forEach { voter ->
            val task = assertIs<Task.Pick>(session.viewFor(voter).task)
            assertEquals(pictures.size - 1, task.options.size)
        }

        // Everybody votes for the first picture that is not theirs.
        ids.forEach { session.send(TableAction.Send(it, listOf("0"))) }
        val scores = session.view.value.scores
        assertEquals(3, scores.values.sum())
        assertEquals(2, scores.values.max(), "the first picture gets the two votes of the others")
    }

    @Test
    fun aRoundNobodyPhotographsInIsOver() {
        val session = LocalGameSession(challenge, players, PartyProfile(), seed = 2, clock = { 0L })
        ids.forEach { session.send(TableAction.Send(it, listOf(Task.SKIP))) }
        val view = session.view.value
        assertTrue(view.resting && view.photos.isEmpty())
        session.send(TableAction.Next)
        assertEquals(2, session.view.value.round)
    }
}
