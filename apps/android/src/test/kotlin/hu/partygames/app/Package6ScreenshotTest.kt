package hu.partygames.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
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

/** The drawing games, to hold beside J01–J06. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h1100dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class Package6ScreenshotTest {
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

    private fun shot(name: String) = captureScreenRoboImage("build/screenshots/p6/$name.png")

    private fun seat() {
        controller.drafts.clear()
        controller.drafts.addAll(listOf("Dóri", "Bence", "Kristóf", "Lili").map { PlayerDraft(it, Language.HU) })
        compose.setContent { PartyApp(controller, StillPlatform) }
    }

    /** Drags one line across the middle of the screen, where the sheet is. */
    private fun doodle(y: Float) {
        compose.onRoot().performTouchInput {
            swipe(Offset(width * 0.25f, height * y), Offset(width * 0.7f, height * (y + 0.05f)))
        }
        compose.waitForIdle()
    }

    private fun sketch(id: String) {
        seat()
        start(id)
        shot("$id-pass")
        tap("Én vagyok, mutasd")
        shot("$id-secret")
        tap("Indulhat az idő")
        doodle(0.45f)
        shot("$id-perform")
    }

    @Test
    fun quickSketch() = sketch("quick-sketch")

    @Test
    fun activity() = sketch("activity")

    @Test
    fun airDraw() = sketch("air-draw")

    @Test
    fun fakeArtist() {
        seat()
        start("fake-artist")
        repeat(4) { peeker ->
            tap("Én vagyok, mutasd")
            shot("fake-secret-$peeker")
            tap("Láttam, elrejtem")
        }
        repeat(8) { line ->
            doodle(0.30f + line * 0.02f)
            if (line == 3) shot("fake-draw")
        }
        shot("fake-vote")
    }
}
