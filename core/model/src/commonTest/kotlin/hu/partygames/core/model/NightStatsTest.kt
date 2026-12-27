package hu.partygames.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class NightStatsTest {
    private val ann = Player(PlayerId("a"), "Ann", Language.EN)
    private val bob = Player(PlayerId("b"), "Bob", Language.EN)

    private fun Map<String, NightRecord>.game(annPoints: Int, bobPoints: Int) =
        plusGame("x", listOf(ann, bob), Scoreboard(), mapOf(ann.id to annPoints, bob.id to bobPoints))

    @Test
    fun aRunOfWinsGrowsBreaksAndIsRemembered() {
        val night = emptyMap<String, NightRecord>().game(3, 1).game(2, 0).game(0, 0).game(1, 4)

        val record = night.getValue("Ann")
        assertEquals(2, record.wins)
        assertEquals(0, record.streak)
        assertEquals(2, record.bestStreak)
        assertEquals(1, night.getValue("Bob").streak)
    }

    @Test
    fun onlySharedGamesCountTogether() {
        assertEquals(Together(1, 5), Together().plus(null).plus(5))
    }
}
