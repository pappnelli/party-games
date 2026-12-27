package hu.partygames.app

import hu.partygames.core.model.Language
import hu.partygames.ui.app.AppController
import hu.partygames.ui.app.Screen
import org.junit.Assert.assertEquals
import org.junit.Test

class WideAdditionsTest {
    private val controller = AppController(Language.HU) { emptyList() }

    @Test
    fun `back from the awards returns to where they were opened`() {
        controller.goTo(Screen.RESULTS)
        controller.goTo(Screen.AWARDS)
        controller.back()
        assertEquals(Screen.RESULTS, controller.screen)

        controller.goTo(Screen.HOME)
        controller.goTo(Screen.AWARDS)
        controller.back()
        assertEquals(Screen.HOME, controller.screen)
    }
}
