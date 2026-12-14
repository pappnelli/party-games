package hu.partygames.games.online.table

import hu.partygames.core.model.PlayerId
import kotlin.test.Test
import kotlin.test.assertEquals

class HiddenRoleTest {
    private val anna = PlayerId("a")
    private val bela = PlayerId("b")
    private val cili = PlayerId("c")

    private fun winners(a: NightRole, b: NightRole, c: NightRole, dead: Set<PlayerId> = emptySet()) =
        nightWinners(mapOf(anna to a, bela to b, cili to c), dead)

    @Test
    fun theVillageWinsByVotingOutAWolf() {
        val result = winners(NightRole.WOLF, NightRole.SEER, NightRole.MINION, setOf(anna))
        assertEquals(setOf(bela), result)
    }

    @Test
    fun theWolvesAndTheMinionWinIfNoWolfDies() {
        val result = winners(NightRole.WOLF, NightRole.SEER, NightRole.MINION, setOf(bela))
        assertEquals(setOf(anna, cili), result)
    }

    @Test
    fun theFoolWinsAloneWhenVotedOut() {
        val result = winners(NightRole.WOLF, NightRole.TANNER, NightRole.SEER, setOf(bela))
        assertEquals(setOf(bela), result)
    }

    @Test
    fun withoutWolvesTheVillageWinsOnlyIfNobodyDies() {
        assertEquals(
            setOf(anna, bela, cili),
            winners(NightRole.VILLAGER, NightRole.SEER, NightRole.DRUNK),
        )
        assertEquals(emptySet(), winners(NightRole.VILLAGER, NightRole.SEER, NightRole.DRUNK, setOf(anna)))
    }

    @Test
    fun aLoneMinionWinsIfSomebodyElseDies() {
        val result = winners(NightRole.MINION, NightRole.SEER, NightRole.DRUNK, setOf(bela))
        assertEquals(setOf(anna), result)
    }

    @Test
    fun aVotedOutHunterTakesTheirPickAlong() {
        val held = mapOf(anna to NightRole.HUNTER, bela to NightRole.WOLF, cili to NightRole.SEER)
        val votes = mapOf(anna to bela, bela to anna, cili to anna)
        val dead = withHunterShot(held, setOf(anna), votes)
        assertEquals(setOf(anna, bela), dead)
        assertEquals(setOf(anna, cili), nightWinners(held, dead))
        assertEquals(setOf(cili), withHunterShot(held, setOf(cili), votes))
    }

    @Test
    fun theExtraRolesAlwaysBringBothMasonsAndFromFourTheHunter() {
        for (players in 3..10) {
            val cards = nightCards(players, extras = true)
            assertEquals(players + 3, cards.size)
            assertEquals(2, cards.count { it == NightRole.MASON })
            assertEquals(if (players > 3) 1 else 0, cards.count { it == NightRole.HUNTER })
        }
    }

    @Test
    fun thePowersFollowTheSizeOfTheCrew() {
        assertEquals(null, power(5, 1))
        assertEquals(Power.PEEK, power(6, 3))
        assertEquals(Power.INVESTIGATE, power(7, 2))
        assertEquals(Power.INVESTIGATE, power(9, 1))
        assertEquals(Power.MAROON, power(10, 5))
        assertEquals(null, power(10, 6))
    }
}
