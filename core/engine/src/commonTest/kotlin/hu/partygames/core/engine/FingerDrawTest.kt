package hu.partygames.core.engine

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class FingerDrawTest {
    @Test
    fun oneFingerStarts() {
        repeat(50) { seed ->
            val drawn = drawFingers(5, 1, Random(seed))
            assertEquals(1, drawn.count { it == 0 })
            assertEquals(4, drawn.count { it == null })
        }
    }

    @Test
    fun teamsDifferByOneAtMost() {
        for (teams in 2..4) {
            for (fingers in teams..10) {
                val sizes = drawFingers(fingers, teams, Random(fingers)).groupingBy { it }.eachCount().values
                assertEquals(teams, sizes.size)
                assertEquals(true, sizes.max() - sizes.min() <= 1)
            }
        }
    }
}
