package hu.partygames.core.content

import hu.partygames.core.model.PartyProfile
import kotlin.test.Test
import kotlin.test.assertEquals

class FreshTest {
    private val cards = (1..6).map { Card("c$it", LocalizedText("lap $it", "card $it")) }

    private fun seen(vararg numbers: Int) = numbers.map { "lap $it".hashCode() }

    @Test
    fun seenCardsStayOutWhileThereAreEnoughNewOnes() {
        val left = cards.fresh(seen(1, 2), PartyProfile(), keep = 3)
        assertEquals(listOf("c3", "c4", "c5", "c6"), left.map { it.id })
    }

    @Test
    fun theRecentlySeenHalfStaysOut() {
        val left = cards.fresh(seen(1, 2, 3, 4, 5, 6), PartyProfile(), keep = 40)
        assertEquals(listOf("c1", "c2", "c3"), left.map { it.id })
    }

    @Test
    fun theOldestComeBackFirstWhenTheNewRunOut() {
        val left = cards.fresh(seen(5, 2, 3, 4, 1), PartyProfile(), keep = 3)
        assertEquals(listOf("c2", "c5", "c6"), left.map { it.id })
    }
}
