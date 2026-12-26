package hu.partygames.app

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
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

/** The board, the companions and the table engine, to hold beside L01–L10. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h1100dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class Package8ScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val controller = AppController(Language.HU) { name ->
        val assets = ApplicationProvider.getApplicationContext<android.app.Application>().assets
        Decks.parse(assets.open("decks/$name.json").bufferedReader().use { it.readText() })
    }

    private fun start(id: String) {
        compose.runOnUiThread {
            controller.goTo(Screen.HOME)
            controller.choose(controller.games.first { it.id == id })
            controller.startGame()
        }
        compose.waitForIdle()
    }

    private fun tap(text: String) {
        compose.onNodeWithText(text).performClick()
        compose.waitForIdle()
    }

    private fun shot(name: String) = captureScreenRoboImage("build/screenshots/p8/$name.png")

    private fun seat() {
        controller.drafts.clear()
        controller.drafts.addAll(listOf("Dóri", "Bence", "Kristóf", "Lili").map { PlayerDraft(it, Language.HU) })
        compose.setContent { PartyApp(controller, StillPlatform) }
    }

    private fun look(id: String, name: String = id) {
        seat()
        start(id)
        shot(name)
    }

    @Test
    fun board() {
        look("party-board", "board-start")
    }

    @Test
    fun knowMe() {
        look("know-me")
        tap("Én vagyok, mutasd")
        shot("know-me-write")
    }

    @Test
    fun cup() = look("cup-night")

    @Test
    fun darkHumour() {
        look("dark-humour")
        tap("Én vagyok, mutasd")
        shot("dark-humour-hand")
    }

    @Test
    fun duel() {
        look("duel-companion")
        tap("Én vagyok, mutasd")
        shot("duel-role")
    }

    @Test
    fun companion() {
        look("rummy", "companion-scores")
        tap("Szabályok")
        shot("companion-rules")
    }
}
