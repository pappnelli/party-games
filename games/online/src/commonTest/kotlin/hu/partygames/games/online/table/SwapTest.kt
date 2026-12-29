package hu.partygames.games.online.table

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SwapTest {
    @Test
    fun anotherCardTakesThePlaceOfTheRoundsCard() {
        val cards = listOf("a", "b", "c")

        assertEquals("b", cards.swapped(1)!![0])
        assertEquals("a", cards.swapped(3)!![2])
        assertEquals(cards, cards.swapped(2)!!.sorted())
        assertNull(listOf("a").swapped(1))
    }
}
