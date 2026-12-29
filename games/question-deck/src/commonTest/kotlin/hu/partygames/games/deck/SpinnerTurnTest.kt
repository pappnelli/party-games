package hu.partygames.games.deck

import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSet
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class SpinnerTurnTest {
    @Test
    fun namedCardsAlternateWhoeverIsBetweenThem() {
        val cards = (1..20).map {
            val text = if (it % 3 == 0) "{1} lép" else "Igyon, aki $it"
            Card("s$it", LocalizedText(text, text))
        }
        val players = listOf("a", "b").map { Player(PlayerId(it), it, Language.HU) }
        val rules = RuleSet(mapOf(SpinnerRules.ROUNDS to 20, SpinnerRules.RULE_LENGTH to 3))
        val game = Spinner(cards)
        var state = game.setup(SetupContext(players, PartyProfile(), rules, Random(3), 0))
        val actors = mutableListOf<String>()
        while (!state.finished) {
            if ("{1}" in state.card!!.text.hu) actors += state.cast.first().name
            state = game.reduce(state, SpinnerAction.Next, ReduceContext(Random(1), 0)).state
        }

        assertEquals(List(actors.size) { if (it % 2 == 0) "a" else "b" }, actors)
    }
}
