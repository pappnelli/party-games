package hu.partygames.app

import hu.partygames.core.model.Language
import hu.partygames.core.model.OwnPack
import hu.partygames.core.model.ProfilePreset
import hu.partygames.core.model.SavedSetup
import hu.partygames.ui.app.AppController
import hu.partygames.ui.app.PlayerDraft
import hu.partygames.ui.app.saveGroup
import hu.partygames.ui.app.seatGroup
import hu.partygames.ui.app.useGroup
import org.junit.Assert.assertEquals
import org.junit.Test

class GroupsTest {
    private fun controller() = AppController(Language.HU) { emptyList() }

    private fun AppController.write(vararg names: String) {
        drafts.clear()
        drafts.addAll(names.map { PlayerDraft(it, Language.HU) })
    }

    @Test
    fun aSavedCompanyComesBackAfterARestart() {
        val first = controller()
        first.write("Anna", " Béla ", "")
        first.profile = ProfilePreset.CHAOS.profile
        first.saveGroup("Kolesz")

        val later = controller()
        later.restore(requireNotNull(SavedSetup.decode(first.snapshot().encode())))
        later.write("Valaki", "Más")
        later.profile = ProfilePreset.entries.first().profile
        later.useGroup(later.groups.single())

        assertEquals(listOf("Anna", "Béla"), later.drafts.map { it.name })
        assertEquals(ProfilePreset.CHAOS.profile, later.profile)
    }

    @Test
    fun theSameNameReplacesAndOnePlayerIsNoCompany() {
        val controller = controller()
        controller.write("Anna", "")
        controller.saveGroup("Egyedül")
        assertEquals(0, controller.groups.size)

        controller.write("Anna", "Béla")
        controller.saveGroup("Kolesz")
        controller.write("Anna", "Cili")
        controller.saveGroup("Kolesz ")
        assertEquals(listOf("Anna", "Cili"), controller.groups.single().players.map { it.name })
    }

    @Test
    fun aCompanyBringsItsRulesAndCanSitDownAtAPhone() {
        val controller = controller()
        controller.write("Anna", "Béla")
        controller.houseRules.set("spinner", "rounds", 40)
        controller.saveGroup("Kolesz")
        controller.houseRules.set("spinner", "rounds", 10)

        controller.seatGroup(controller.groups.single())

        assertEquals(listOf("Anna", "Béla"), controller.online.seats.map { it.name })
        assertEquals(mapOf("rounds" to 40), controller.houseRules.numbersOf("spinner"))
    }

    @Test
    fun aCompanyRemembersWhichOwnPacksItLeavesOut() {
        val controller = controller()
        controller.write("Anna", "Béla")
        controller.library.packs.add(OwnPack("munka", "Munkahelyi", "quiz", on = false))
        controller.library.packs.add(OwnPack("kolesz", "Kolis", "quiz"))
        controller.saveGroup("Kolesz")
        controller.library.packs[0] = controller.library.packs[0].copy(on = true)
        controller.library.packs[1] = controller.library.packs[1].copy(on = false)
        controller.library.packs.add(OwnPack("uj", "Új", "quiz"))

        controller.useGroup(controller.groups.single())

        assertEquals(listOf(false, true, true), controller.library.packs.map { it.on })
    }
}
