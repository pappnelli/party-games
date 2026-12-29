package hu.partygames.core.content

import hu.partygames.core.engine.RuleSchema
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.model.PartyProfile
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DealingTest {
    private val cards = (0 until 60).map {
        Card("c$it", LocalizedText("lap $it", "card $it"), spice = it % 4, level = it % 3 + 1)
    }

    private fun context(key: String, value: Int, spice: Int = 3) = SetupContext(
        players = emptyList(),
        profile = PartyProfile(spice = spice),
        rules = RuleSchema(listOf(Grade.setting, Heat.setting)).resolve(mapOf(key to value)),
        random = Random(4),
    )

    @Test
    fun withoutAChoiceTheWholeDeckIsShuffled() {
        val dealt = cards.dealt(context(Grade.KEY, Grade.MIXED), 9)
        assertEquals(cards.shuffled(Random(4)), dealt)
    }

    @Test
    fun aPickedLevelBringsOnlyThatLevelAndTheCardsWithoutOne() {
        val own = Card("own", LocalizedText("saját", "own"))
        val dealt = (cards + own).dealt(context(Grade.KEY, Grade.HARD), 9)
        assertEquals(setOf(0, 3), dealt.map { it.level }.toSet())
        assertEquals(21, dealt.size)
    }

    @Test
    fun aRisingGameClimbsOverThePlannedCardsAndLosesNone() {
        val dealt = cards.dealt(context(Grade.KEY, Grade.RISING), 9)
        assertEquals(listOf(1, 1, 1, 2, 2, 2, 3, 3, 3), dealt.take(9).map { it.level })
        assertEquals(cards.toSet(), dealt.toSet())
        assertEquals(cards.size, dealt.size)
    }

    @Test
    fun gettingBolderStaysWithinWhatThePartyAllows() {
        val dealt = cards.dealt(context(Heat.KEY, Heat.RISING, spice = 1), 4)
        assertEquals(listOf(0, 0, 1, 1), dealt.take(4).map { it.spice })
        assertTrue(dealt.all { it.spice <= 1 })
    }

    @Test
    fun aDeckWithoutLevelsIsDealtWhateverIsPicked() {
        val plain = cards.map { it.copy(level = 0) }
        assertEquals(cards.size, plain.dealt(context(Grade.KEY, Grade.EASY), 5).size)
        assertEquals(cards.size, plain.dealt(context(Grade.KEY, Grade.RISING), 5).size)
    }

    @Test
    fun aLevelTooSmallForTheTableGivesWayToTheWholeDeck() {
        val easy = context(Grade.KEY, Grade.EASY)
        assertEquals(20, cards.dealtEnough(easy, 20).size)
        assertEquals(cards.size, cards.dealtEnough(context(Grade.KEY, Grade.EASY), 21).size)
    }
}
