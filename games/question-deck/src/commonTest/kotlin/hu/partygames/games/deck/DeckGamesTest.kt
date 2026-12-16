package hu.partygames.games.deck

import hu.partygames.core.model.PlayerId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

private val ids = players.map { it.id }
private val truthsAndDares = cards(10, "truth") + cards(10, "dare")

class DeckGamesTest {
    @Test
    fun paranoiaShowsTheQuestionOnlyToTheAsker() {
        val game = session(Paranoia(cards(20)))
        assertNull(game.view.value.question)
        game.send(ParanoiaAction.ShowQuestion)
        assertNotNull(game.view.value.question)
        game.send(ParanoiaAction.Name(ids.first { it != game.view.value.asker.id }))
        assertNull(game.view.value.question)
    }

    @Test
    fun spinnerRulesExpire() {
        val game = session(Spinner(cards(40, "rule")), rules = mapOf(SpinnerRules.RULE_LENGTH to 2))
        repeat(5) { game.send(SpinnerAction.Next) }
        assertEquals(2, game.view.value.activeRules.size)
    }

    @Test
    fun spinnerRuleCanLastUntilTheNextOne() {
        val rules = mapOf(SpinnerRules.RULE_LENGTH to SpinnerRules.UNTIL_NEXT)
        val one = session(Spinner(cards(1, "rule") + cards(10)), rules = rules)
        repeat(11) { one.send(SpinnerAction.Next) }
        assertEquals(1, one.view.value.activeRules.size)

        val many = session(Spinner(cards(40, "rule")), rules = rules)
        repeat(5) { many.send(SpinnerAction.Next) }
        assertEquals(1, many.view.value.activeRules.size)
    }

    @Test
    fun refusingADareCosts() {
        val game = session(TruthOrDare(truthsAndDares))
        val who = game.view.value.current.id
        game.send(TruthOrDareAction.Choose(truth = false))
        game.send(TruthOrDareAction.Refuse)
        assertEquals(mapOf(who to 3), game.scoreboard.value.sips)
    }

    @Test
    fun randomPlayAlwaysEnds() {
        playRandomly(
            Spinner(cards(40)),
            ids.map { SpinnerAction.Toggle(it) } + SpinnerAction.Next + SpinnerAction.Skip,
        )
        playRandomly(
            TruthOrDare(truthsAndDares),
            listOf(
                TruthOrDareAction.Choose(true),
                TruthOrDareAction.Choose(false),
                TruthOrDareAction.Done,
                TruthOrDareAction.Refuse,
                TruthOrDareAction.Skip,
            ),
        )
        playRandomly(
            Paranoia(cards(30)),
            ids.map { ParanoiaAction.Name(it) } + ParanoiaAction.ShowQuestion + ParanoiaAction.FlipCoin +
                ParanoiaAction.PayToKnow + ParanoiaAction.Next,
        )
        playRandomly(
            Provocateur(cards(10)),
            ids.map { ProvocateurAction.Vote(it) } + ProvocateurAction.Vote(null as PlayerId?) +
                ProvocateurAction.StartDebate + ProvocateurAction.EndDebate,
        )
    }
}
