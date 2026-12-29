package hu.partygames.core.model

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SuggestTest {
    private val games = (0 until 20).map { Choice(MixCandidate("g$it", "family${it % 5}", 5 + it % 4 * 4), 2 + it % 4) }
    private val seeds = 0 until 100

    private fun often(mood: Mood, what: (List<Suggestion>) -> Boolean) =
        seeds.count { what(suggest(games, mood, Random(it))) }

    @Test
    fun aGameAskedForAgainIsOfferedMostOfTheTime() {
        val habits = mapOf("g7" to Habit(started = 4, finished = 4, again = 3))
        val offered = often(Mood(5, habits)) { list -> list.any { it == Suggestion("g7", Why.LOVED) } }
        assertTrue(offered > 90, "$offered")
    }

    @Test
    fun aGameGivenUpOrPlayedTonightIsNotOffered() {
        val habits = mapOf("g3" to Habit(started = 2, dropped = 2))
        assertEquals(0, often(Mood(5, habits)) { list -> list.any { it.id == "g3" } })
        assertEquals(
            0,
            often(Mood(5, tonight = listOf("g4", "g5"))) { list ->
                list.any { it.id in setOf("g4", "g5") }
            },
        )
    }

    @Test
    fun theThreeAreOfDifferentKinds() {
        assertEquals(100, often(Mood(4)) { list -> list.map { it.id.drop(1).toInt() % 5 }.toSet().size == 3 })
    }

    @Test
    fun favouritesFollowTheHabits() {
        val habits = mapOf(
            "loved" to Habit(started = 3, finished = 3, again = 2),
            "bad" to Habit(started = 1, dropped = 1),
            "once" to Habit(started = 1, finished = 1),
        )
        assertEquals(listOf("loved", "usual"), habits.favourites(listOf("bad", "usual")))
        assertFalse("once" in habits.favourites(emptyList()))
    }

    @Test
    fun onlyASingleLeaderLeads() {
        assertEquals("A", mapOf("A" to NightRecord(points = 3), "B" to NightRecord(points = 1)).leader())
        assertNull(mapOf("A" to NightRecord(points = 3), "B" to NightRecord(points = 3)).leader())
        assertNull(mapOf("A" to NightRecord()).leader())
    }
}
