package hu.partygames.games.roles

import hu.partygames.core.engine.LocalGameSession
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val ids = players.map { it.id }
private val words = cards(10)
private val places = cards(10) { "Beach: a, b, c $it" }
private val case = cards(2, AlibiTags.CASE) + cards(8, AlibiTags.QUESTION)

class SecretGamesTest {
    @Test
    fun onlyTheSpyDoesNotSeeThePlace() {
        val game = session(Spy(places))
        var spies = 0
        repeat(players.size) {
            game.send(SpyAction.Peek)
            val view = game.view.value
            val peeker = view.dealing.peeker(view.players)
            if (view.spy == peeker.id) spies++ else assertNull(view.spy)
            assertEquals(view.spy != peeker.id, view.placeVisible)
            game.send(SpyAction.Hide)
        }
        assertEquals(1, spies)
    }

    @Test
    fun theMurdererWinsWhenTheyCannotBeOutvoted() {
        val six = (0..5).map { Player(PlayerId("$it"), "P$it", Language.HU) }
        val game = LocalGameSession(Murderer(), six, PartyProfile(), seed = 3)
        val roles = mutableMapOf<PlayerId, SecretRole>()
        six.forEach { player ->
            game.send(MurdererAction.Peek)
            roles[player.id] = game.view.value.roles.getValue(player.id)
            game.send(MurdererAction.Hide)
        }
        assertTrue(game.view.value.roles.isEmpty())
        val murderer = roles.filterValues { it == SecretRole.MURDERER }.keys.single()
        var steps = 0
        while (game.view.value.phase != MurderPhase.RESULT && steps++ < 100) {
            val view = game.view.value
            val someone = view.alive.first { it.id != murderer }.id
            when (view.phase) {
                MurderPhase.KILL -> game.send(MurdererAction.Choose(someone))

                // The doctor protects someone else, the detective looks around.
                MurderPhase.SAVE -> game.send(MurdererAction.Choose(murderer))

                MurderPhase.CHECK -> game.send(MurdererAction.Choose(someone))

                MurderPhase.CHECKED -> game.send(MurdererAction.Sleep)

                else -> game.send(MurdererAction.Vote(null))
            }
        }
        assertTrue(game.view.value.murderersWon)
        assertEquals(1, game.view.value.scores[murderer])
    }

    @Test
    fun randomPlayAlwaysEnds() {
        playRandomly(
            Insider(words),
            ids.map { InsiderAction.Accuse(it) } + InsiderAction.Peek + InsiderAction.Hide + InsiderAction.Found +
                InsiderAction.TimeUp + InsiderAction.Next,
        )
        playRandomly(
            Spy(places),
            ids.map { SpyAction.Accuse(it) } + SpyAction.Peek + SpyAction.Hide + SpyAction.GoVote +
                SpyAction.SpyGuesses + SpyAction.Guess(true) + SpyAction.Guess(false) + SpyAction.Next,
        )
        playRandomly(
            Alibi(case),
            listOf(
                AlibiAction.Continue,
                AlibiAction.Answered,
                AlibiAction.Mismatch(0),
                AlibiAction.Mismatch(1),
                AlibiAction.Verdict,
            ),
        )
    }
}
