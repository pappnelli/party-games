package hu.partygames.games.drawing

import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.LocalGameSession
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import kotlin.test.Test
import kotlin.test.assertEquals

class TeamsTest {
    private val cards = (0 until 30).map { Card("c$it", LocalizedText("kutya $it", "dog $it")) }
    private val players = (0 until 5).map { PlayerId("p$it") }.map { Player(it, it.value, Language.HU) }

    @Test
    fun agreedTeamsTakeTurnsAndScoreTogether() {
        val (a, b, c, d, e) = players.map { it.id }
        val session = LocalGameSession(
            Sketch(cards, teams = true),
            players,
            PartyProfile(),
            mapOf(SketchRules.ROUNDS to 1),
            seed = 1,
            teams = listOf(listOf(c, d), listOf(e, a, b)),
        )
        val turns = mutableListOf<PlayerId>()
        while (!session.view.value.finished) {
            val view = session.view.value
            turns += view.performer.id
            session.send(SketchAction.Show)
            session.send(SketchAction.Start)
            val mate = view.players.first { it != view.performer && view.team(it) == view.team(view.performer) }
            session.send(SketchAction.Guessed(mate.id))
        }
        // The first to play opens; the smaller team gets just as many turns.
        assertEquals(listOf(a, c, b, d, e, c), turns)
        assertEquals(players.associate { it.id to 3 }, session.view.value.scores)
    }
}
