package hu.partygames.core.model

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PartyMixTest {
    private val games = (0 until 40).map { MixCandidate("g$it", "family${it % 6}", 5 + it % 4 * 3) }

    @Test
    fun theMixLastsAsLongAsWished() {
        for (minutes in listOf(30, 45, 60, 90)) {
            repeat(50) { seed ->
                val mix = planMix(games, Random(seed), MixWish(minutes))
                val total = mix.sumOf { it.minutes }
                assertTrue(total in minutes - 5..minutes + 5, "seed $seed: $total for $minutes")
                assertEquals(mix.size, mix.map { it.id }.toSet().size)
            }
        }
    }

    @Test
    fun itBuildsUpToTheBiggestGame() = repeat(50) { seed ->
        val mix = planMix(games, Random(seed))
        assertEquals(mix.maxOf { it.minutes }, mix.last().minutes)
        assertEquals(mix.minOf { it.minutes }, mix.first().minutes)
    }

    @Test
    fun theOpeningKindComesFirst() = repeat(50) { seed ->
        assertEquals("family3", planMix(games, Random(seed), MixWish(opening = setOf("family3"))).first().family)
    }

    @Test
    fun aMoodKeepsToItsKindsAndFavouritesComeIn() = repeat(50) { seed ->
        val mood = setOf("family1", "family2")
        val mix = planMix(games, Random(seed), MixWish(30, mood) { if (it == "g7") 2f else 0f })
        assertTrue(mix.all { it.family in mood })
        assertTrue(mix.any { it.id == "g7" })
    }

    @Test
    fun teamsAreEvenAndTheirPointsFair() {
        val teams = drawTeams(listOf("A", "B", "C", "D", "E"), 2, Random(1))
        assertEquals(listOf(2, 3), teams.values.groupingBy { it }.eachCount().values.sorted())
        val night = mapOf("A" to 4, "B" to 2, "C" to 3).mapValues { NightRecord(points = it.value) }
        val standings = night.teamStandings(mapOf("A" to 0, "B" to 0, "C" to 1))
        // Three points alone are worth six for two.
        assertEquals(listOf(6, 6), standings.map { it.points })
    }
}
