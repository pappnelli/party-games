package hu.partygames.app

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import hu.partygames.core.model.Language
import hu.partygames.ui.app.AppController
import hu.partygames.ui.app.PartyApp
import hu.partygames.ui.app.Screen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The way into a room, to hold beside M01 and M02. The rooms themselves are in the online test. */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h1100dp-xhdpi")
class Package9ScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private fun open() {
        val controller = AppController(Language.HU) { emptyList() }
        controller.goTo(Screen.ONLINE)
        compose.mainClock.autoAdvance = false
        compose.setContent { PartyApp(controller, StillPlatform) }
        compose.mainClock.advanceTimeBy(1_000)
    }

    private fun tap(text: String) {
        compose.onNodeWithText(text).performClick()
        compose.mainClock.advanceTimeBy(1_000)
    }

    private fun shot(name: String) = captureScreenRoboImage("build/screenshots/p9/$name.png")

    @Test
    fun start() {
        open()
        shot("start")
    }

    @Test
    fun host() {
        open()
        tap("Szobát nyitok")
        shot("host")
    }

    @Test
    fun join() {
        open()
        tap("Csatlakozom")
        shot("join")
    }
}
