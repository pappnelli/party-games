package hu.partygames.app

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import hu.partygames.core.content.Decks
import hu.partygames.core.model.Language
import hu.partygames.ui.app.AppController
import hu.partygames.ui.app.PartyApp
import hu.partygames.ui.app.PlayerDraft
import hu.partygames.ui.app.Screen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The main flow, the settings and the empty states, to hold beside the design. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h1200dp-xhdpi")
class Package1ScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private fun controller() = AppController(Language.HU) { name ->
        val assets = ApplicationProvider.getApplicationContext<android.app.Application>().assets
        Decks.parse(assets.open("decks/$name.json").bufferedReader().use { it.readText() })
    }

    private fun AppController.seat(vararg names: String) {
        drafts.clear()
        drafts.addAll(names.map { PlayerDraft(it, Language.HU) })
    }

    private fun AppController.play(id: String) {
        choose(games.first { it.id == id })
        startGame()
        finishGame()
    }

    private fun capture(name: String, prepare: AppController.() -> Unit) {
        val controller = controller().apply(prepare)
        captureRoboImage("build/screenshots/p1/$name.png") { PartyApp(controller, StillPlatform) }
    }

    @Test
    fun screens() {
        val names = arrayOf("Dóri", "Bence", "Kristóf", "Lili")
        capture("settings") { goTo(Screen.SETTINGS) }
        capture("language") { firstRun() }
        capture("welcome") {
            firstRun()
            goTo(Screen.WELCOME)
        }
        capture("help") { goTo(Screen.HELP) }
        capture("chaos") {
            chaos.on = true
            chaos.own.add("Csak bal kézzel ihatsz.")
            goTo(Screen.CHAOS)
        }
        capture("decks-empty") { goTo(Screen.DECKS) }
        capture("awards-empty") { goTo(Screen.AWARDS) }
        capture("mix") {
            seat(*names)
            offerMix()
        }
        capture("results") {
            seat(*names)
            play("never-have-i-ever")
        }
        capture("awards") {
            seat(*names)
            play("never-have-i-ever")
            goTo(Screen.AWARDS)
        }
        capture("setup-bomb") {
            seat(*names)
            choose(games.first { it.id == "bomb" })
            goTo(Screen.GAME_SETUP)
        }
    }

    @Test
    @OptIn(ExperimentalRoborazziApi::class)
    fun dialogsAndTaps() {
        val controller = controller().apply {
            seat("Dóri", "Bence")
            choose(games.first { it.id == "spy" })
        }
        compose.setContent { PartyApp(controller, StillPlatform) }
        compose.onNodeWithText("Kém. Ennyi játékos kell", substring = true).performClick()
        compose.waitForIdle()
        captureScreenRoboImage("build/screenshots/p1/few-players.png")

        compose.runOnUiThread {
            controller.seat("Dóri", "Bence", "Kristóf", "Lili")
            controller.profile = controller.profile.copy(drinking = 2)
            controller.choose(controller.games.first { it.id == "paranoia" })
            controller.goTo(Screen.GAME_SETUP)
        }
        compose.waitForIdle()
        compose.onNodeWithText("Játsszunk!").performClick()
        compose.waitForIdle()
        captureScreenRoboImage("build/screenshots/p1/dialog-adults.png")
        compose.onNodeWithText("Igen, mind elmúltunk 18").performClick()
        compose.waitForIdle()
        captureScreenRoboImage("build/screenshots/p1/handover.png")
        compose.onNodeWithContentDescription("Játék vége").performClick()
        compose.waitForIdle()
        captureScreenRoboImage("build/screenshots/p1/dialog-exit.png")
    }
}
