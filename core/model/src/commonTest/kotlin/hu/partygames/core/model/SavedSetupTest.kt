package hu.partygames.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SavedSetupTest {
    @Test
    fun survivesARoundTrip() {
        val setup = SavedSetup(
            language = Language.HU,
            players = listOf(SavedPlayer("Zsófi", Language.HU), SavedPlayer("Bob", Language.EN)),
            profile = ProfilePreset.CHAOS.profile,
            houseRules = mapOf("rounds" to 40),
            room = SavedRoom("example.org", "ABCD", "token", 1L),
            groups = listOf(
                SavedGroup("Kolesz", listOf(SavedPlayer("Zsófi", Language.HU)), ProfilePreset.CHAOS.profile),
            ),
        )
        assertEquals(setup, SavedSetup.decode(setup.encode()))
    }

    @Test
    fun damagedDataIsIgnored() {
        assertNull(SavedSetup.decode("not json"))
        assertNull(SavedSetup.decode("""{"language":"HU","profile":{"drinking":9}}"""))
    }
}
