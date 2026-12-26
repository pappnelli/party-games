package hu.partygames.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import hu.partygames.core.content.Decks
import hu.partygames.core.model.Language
import hu.partygames.ui.app.AppController
import hu.partygames.ui.app.PartyApp
import hu.partygames.ui.app.PlayerDraft
import hu.partygames.ui.app.Screen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The back button must not throw a running game away without asking. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h1100dp-xhdpi")
class BackDuringPlayTest {
    @get:Rule
    val compose = createComposeRule()

    private val controller = AppController(Language.HU) { name ->
        val assets = ApplicationProvider.getApplicationContext<android.app.Application>().assets
        Decks.parse(assets.open("decks/$name.json").bufferedReader().use { it.readText() })
    }

    private fun back() {
        compose.runOnUiThread { controller.back() }
        compose.waitForIdle()
    }

    @Test
    fun backAsksBeforeLeavingTheGame() {
        controller.drafts.clear()
        controller.drafts.addAll(listOf("Dóri", "Bence", "Lili").map { PlayerDraft(it, Language.HU) })
        compose.setContent { PartyApp(controller, StillPlatform) }
        compose.runOnUiThread {
            controller.choose(controller.games.first { it.id == "spinner" })
            controller.startGame()
        }
        compose.waitForIdle()

        back()
        compose.onNodeWithText("Vége a játéknak?").assertIsDisplayed()
        assertEquals(Screen.PLAYING, controller.screen)

        back()
        compose.onNodeWithText("Vége a játéknak?").assertDoesNotExist()
        assertEquals(Screen.PLAYING, controller.screen)

        back()
        compose.onNodeWithText("Igen, nézzük az eredményt").performClick()
        compose.waitForIdle()
        assertEquals(Screen.RESULTS, controller.screen)
    }
}
