package hu.partygames.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ConsequenceTest {
    private val anna = PlayerId("anna")

    @Test
    fun weightIsTranslatedByDrinkingLevel() {
        val consequence = Consequence(anna, weight = 2)
        assertEquals(Penalty.Points(2), consequence.toPenalty(PartyProfile(drinking = 0)))
        assertEquals(Penalty.Sips(1), consequence.toPenalty(PartyProfile(drinking = 1)))
        assertEquals(Penalty.Sips(2), consequence.toPenalty(PartyProfile(drinking = 2)))
        assertEquals(Penalty.Sips(3), consequence.toPenalty(PartyProfile(drinking = 3)))
    }

    @Test
    fun alcoholFreeModeNeverRecordsSips() {
        val board = Scoreboard().apply(Consequence(anna, 3), PartyProfile(drinking = 0))
        assertTrue(board.sips.isEmpty())
        assertEquals(3, board.lostPoints[anna])
    }

    @Test
    fun waterBreakIsDueWhenCrossingTheThreshold() {
        val before = Scoreboard(sips = mapOf(anna to 9))
        val after = before.apply(Consequence(anna, 2), PartyProfile(drinking = 2))
        assertTrue(after.needsWater(anna, before))
        assertFalse(after.needsWater(anna, after))
    }

    @Test
    fun aPlayerCannotSitAtTwoDevices() {
        assertFailsWith<IllegalArgumentException> {
            SeatingPlan(mapOf(DeviceId("a") to listOf(anna), DeviceId("b") to listOf(anna)), hasSharedScreen = true)
        }
    }
}
