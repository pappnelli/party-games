package hu.partygames.app

import hu.partygames.games.online.OnlineCatalog
import hu.partygames.ui.app.gameCatalog
import hu.partygames.ui.app.twists.TwistTable
import hu.partygames.ui.app.twists.Twists
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TwistsTest {
    private val games = (gameCatalog { emptyList() }.map { it.id } + OnlineCatalog.map { it.id }).distinct()

    @Test
    fun everyGameHasVariedTwists() {
        val thin = games.filter { game ->
            val twists = Twists.of(game)
            twists.size < 5 || twists.map { it.kind }.distinct().size < 3
        }
        assertEquals(emptyList<String>(), thin)
    }

    @Test
    fun keysAreUniqueAndSafeToStore() {
        games.forEach { game ->
            val keys = Twists.of(game).map { it.key }
            assertEquals(game, keys.distinct(), keys)
            assertTrue(game, keys.none { ',' in it })
            Twists.of(game).forEach { assertTrue(game, it.text.hu.isNotBlank() && it.text.en.isNotBlank()) }
        }
    }

    @Test
    fun aShuffledTableDrawsAnewEachRound() {
        val table = TwistTable(Twists.of("spinner"), shuffle = true, random = Random(1))
        table.at("1")
        val first = table.inForce.single()
        table.at("1")
        assertEquals(first, table.inForce.single())
        table.at("2")
        assertNotEquals(first, table.inForce.single())
    }
}
