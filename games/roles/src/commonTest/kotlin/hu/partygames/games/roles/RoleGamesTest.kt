package hu.partygames.games.roles

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

private val ids = players.map { it.id }
private val topics = cards(10) { "Animals: lion, zebra, owl $it" }
private val lifeboat = cards(5, "scenario") + cards(10, "role")

class RoleGamesTest {
    @Test
    fun eachPeekShowsTheWordOrTheRoleNeverBoth() {
        val game = session(Chameleon(topics))
        var chameleons = 0
        repeat(players.size) {
            assertNull(game.view.value.chameleon)
            assertNull(game.view.value.secretWord)
            game.send(ChameleonAction.Peek)
            val view = game.view.value
            if (view.chameleon == view.peeker.id) {
                chameleons++
                assertNull(view.secretWord)
            } else {
                assertNull(view.chameleon)
                assertNotNull(view.secretWord)
            }
            game.send(ChameleonAction.Hide)
        }
        assertEquals(1, chameleons)
    }

    @Test
    fun theTargetIsHiddenWhileGuessing() {
        val game = session(Frequency(cards(10) { "a|b" }))
        game.send(FrequencyAction.ShowTarget)
        val target = assertNotNull(game.view.value.target)
        game.send(FrequencyAction.HideTarget)
        assertNull(game.view.value.target)
        game.send(FrequencyAction.Turn(target))
        game.send(FrequencyAction.Lock)
        assertEquals(4, game.view.value.teamScore)
    }

    @Test
    fun randomPlayAlwaysEnds() {
        playRandomly(
            Chameleon(topics),
            ids.map { ChameleonAction.Accuse(it) } + ChameleonAction.Peek + ChameleonAction.Hide +
                ChameleonAction.GoVote + ChameleonAction.Guess(true) + ChameleonAction.Guess(false) +
                ChameleonAction.Next,
        )
        playRandomly(
            Lifeboat(lifeboat),
            ids.map { LifeboatAction.Save(it) } + LifeboatAction.Begin + LifeboatAction.NextSpeaker +
                LifeboatAction.Next,
        )
        playRandomly(
            Frequency(cards(20) { "a|b" }),
            listOf(
                FrequencyAction.ShowTarget,
                FrequencyAction.HideTarget,
                FrequencyAction.Turn(30),
                FrequencyAction.Lock,
                FrequencyAction.Next,
            ),
        )
    }
}
