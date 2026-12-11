package hu.partygames.core.model

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PartyMixTest {
    private val games = (0 until 20).map { MixCandidate("g$it", "family${it % 6}", 5 + it % 4 * 3) }

    @Test
    fun theMixLastsAboutThreeQuartersOfAnHour() {
        repeat(50) { seed ->
            val mix = planMix(games, Random(seed))
            assertTrue(mix.sumOf { it.minutes } in 40..50, "seed $seed: ${mix.sumOf { it.minutes }}")
            assertEquals(mix.size, mix.map { it.id }.toSet().size)
        }
    }

    @Test
    fun aPreferredFamilyComesFirst() {
        assertEquals("family3", planMix(games, Random(1), setOf("family3")).first().family)
    }
}
