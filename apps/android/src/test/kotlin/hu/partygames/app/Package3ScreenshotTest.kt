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

/** The quick and the musical games, to hold beside G08–G13 and I07–I09. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h1100dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class Package3ScreenshotTest {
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

    private fun shot(name: String) = captureScreenRoboImage("build/screenshots/p3/$name.png")

    private fun seat() {
        controller.drafts.clear()
        controller.drafts.addAll(listOf("Dóri", "Bence", "Kristóf", "Lili").map { PlayerDraft(it, Language.HU) })
        compose.setContent { PartyApp(controller, StillPlatform) }
    }

    @Test
    fun quick() {
        seat()
        start("bomb")
        tap("Gyújtsd meg!")
        shot("bomb")
        start("five-seconds")
        shot("five-ready")
        tap("Mutasd és indítsd")
        shot("five-running")
        start("categories")
        tap("Indulhat")
        shot("categories")
        start("heads-up")
        tap("Indulhat")
        shot("heads-up")
        start("fastest-hand")
        shot("fastest")
    }

    @Test
    @Config(sdk = [35], qualifiers = "w891dp-h412dp-land-xhdpi")
    fun sideways() {
        seat()
        start("heads-up")
        tap("Indulhat")
        shot("heads-up-land")
    }

    @Test
    fun music() {
        seat()
        start("song-association")
        tap("Mutasd a szót")
        shot("song")
        start("hum")
        tap("Én vagyok, mutasd")
        shot("hum")
        start("emoji")
        shot("puzzle")
        tap("Mutasd a megoldást")
        shot("puzzle-solved")
    }
}
