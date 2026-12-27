package hu.partygames.app

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import hu.partygames.core.model.Language
import hu.partygames.ui.app.AppController
import hu.partygames.ui.app.PartyApp
import hu.partygames.ui.app.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The room code can be typed: the boxes only picture a real text field, which has to be laid out. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h1100dp-xhdpi")
class CodeEntryTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun backFromJoiningReturnsToTheChoice() {
        val controller = AppController(Language.HU) { emptyList() }
        controller.goTo(Screen.ONLINE)
        compose.mainClock.autoAdvance = false
        compose.setContent { PartyApp(controller, StillPlatform) }
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Csatlakozom").performClick()
        compose.mainClock.advanceTimeBy(1_000)

        compose.runOnUiThread { controller.back() }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)

        assertEquals(Screen.ONLINE, controller.screen)
        compose.onNodeWithText("Szobát nyitok").assertExists()
    }

    @Test
    fun typedLettersReachTheCode() {
        val controller = AppController(Language.HU) { emptyList() }
        controller.goTo(Screen.ONLINE)
        compose.mainClock.autoAdvance = false
        compose.setContent { PartyApp(controller, StillPlatform) }
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Csatlakozom").performClick()
        compose.mainClock.advanceTimeBy(1_000)

        val field = compose.onNodeWithContentDescription("Szobakód")
        field.performTextInput("vhgt")
        compose.mainClock.advanceTimeBy(1_000)

        assertEquals("VHGT", controller.online.code)
        // A field that is not laid out has no text layout, and a browser then drops what is typed.
        val layouts = mutableListOf<TextLayoutResult>()
        field.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        assertTrue("the text field is not laid out", layouts.isNotEmpty())
    }
}
