package hu.partygames.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class EveningTest {
    private val anna = Player(PlayerId("p0"), "Anna", Language.HU)
    private val bob = Player(PlayerId("p1"), "Bob", Language.EN)

    @Test
    fun resultsAddUpAcrossGames() {
        val board = Scoreboard(sips = mapOf(bob.id to 3))
        val night = emptyMap<String, NightRecord>()
            .plusGame("spy", listOf(anna, bob), board, mapOf(anna.id to 2))
            .plusGame("spy", listOf(anna, bob), board, emptyMap())

        val bobs = NightRecord(
            lasts = 1,
            blanks = 1,
            sips = 6,
            games = 2,
            history = listOf(0, 0),
            played = listOf("spy", "spy"),
            drinks = listOf(3, 3),
        )
        assertEquals(bobs, night["Bob"])
        val awards = night.awards().associateBy { it.kind }
        assertEquals(listOf("Anna"), awards.getValue(AwardKind.CHAMPION).names)
        assertEquals(listOf("Bob"), awards.getValue(AwardKind.THIRSTIEST).names)
        assertEquals(listOf("Anna"), awards.getValue(AwardKind.CLEAR_HEAD).names)
    }

    @Test
    fun anEmptyNightHasNoAwards() {
        assertEquals(emptyList(), emptyMap<String, NightRecord>().awards())
    }
}
