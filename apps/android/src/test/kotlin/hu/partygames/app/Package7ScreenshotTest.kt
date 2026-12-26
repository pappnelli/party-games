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

/** The card games, to hold beside K01–K04. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h1100dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class Package7ScreenshotTest {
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

    private fun shot(name: String) = captureScreenRoboImage("build/screenshots/p7/$name.png")

    private fun seat() {
        controller.drafts.clear()
        controller.drafts.addAll(listOf("Dóri", "Bence", "Kristóf", "Lili").map { PlayerDraft(it, Language.HU) })
        compose.setContent { PartyApp(controller, StillPlatform) }
    }

    @Test
    fun kingsCup() {
        seat()
        start("kings-cup")
        shot("kings-start")
        tap("Húzz lapot")
        shot("kings-card")
    }

    @Test
    fun bus() {
        seat()
        start("bus")
        shot("bus-colour")
        tap("Piros")
        shot("bus-answer")
        tap("Tovább")
        repeat(3) {
            tap("Piros")
            tap("Tovább")
        }
        shot("bus-higher")
    }

    @Test
    fun horseRace() {
        seat()
        start("horse-race")
        shot("horse-bet")
        repeat(4) { tap("Kőr") }
        repeat(3) { tap("Következő lap") }
        shot("horse-race")
    }

    @Test
    fun twentyOne() {
        seat()
        start("twenty-one")
        shot("21-count")
        tap("Ki mondta a 21-et?")
        tap("Bence")
        shot("21-rule")
    }
}
