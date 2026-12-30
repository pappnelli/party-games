package hu.partygames.app

import androidx.compose.ui.test.junit4.createComposeRule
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

    private fun open(screen: Screen, setUp: AppController.() -> Unit = {}) {
        val controller = AppController(Language.HU) { emptyList() }
        controller.setUp()
        controller.goTo(screen)
        compose.mainClock.autoAdvance = false
        compose.setContent { PartyApp(controller, StillPlatform) }
        compose.mainClock.advanceTimeBy(1_000)
    }

    private fun shot(name: String) = captureScreenRoboImage("build/screenshots/p9/$name.png")

    @Test
    fun party() {
        open(Screen.PARTY) { drafts[0] = drafts[0].copy(name = "Dóri") }
        shot("party")
    }

    @Test
    fun join() {
        open(Screen.ONLINE)
        shot("join")
    }

    @Test
    fun television() {
        open(Screen.ONLINE) { online.screenOnly = true }
        shot("tv")
    }

    @Test
    fun roomGame() {
        open(Screen.ROOM_GAME) {
            drafts[0] = drafts[0].copy(name = "Dóri")
        }
        shot("room-game")
    }
}
