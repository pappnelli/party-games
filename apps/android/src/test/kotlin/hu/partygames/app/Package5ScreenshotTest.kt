package hu.partygames.app

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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

/** The scale, writing and getting-to-know games, to hold beside H06, I01–I06 and I10. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h1100dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class Package5ScreenshotTest {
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

    private fun shot(name: String) = captureScreenRoboImage("build/screenshots/p5/$name.png")

    private fun seat() {
        controller.drafts.clear()
        controller.drafts.addAll(listOf("Dóri", "Bence", "Kristóf", "Lili").map { PlayerDraft(it, Language.HU) })
        compose.setContent { PartyApp(controller, StillPlatform) }
    }

    /** Fills every line of one writer and hides them. */
    private fun write(name: String?) {
        tap("Én vagyok, mutasd")
        val fields = compose.onAllNodes(hasSetTextAction())
        repeat(fields.fetchSemanticsNodes().size) { fields[it].performTextInput("Egy mondat ${it + 1}") }
        compose.waitForIdle()
        name?.let(::shot)
        tap("Kész, elrejtem")
    }

    private fun writing(id: String) {
        seat()
        start(id)
        write("$id-write")
        repeat(3) { write(null) }
        shot("$id-guess")
        tap("Fedd fel")
        shot("$id-reveal")
    }

    @Test
    fun whoSaidIt() = writing("who-said-it")

    @Test
    fun twoTruths() = writing("two-truths")

    @Test
    fun frequency() {
        seat()
        start("frequency")
        tap("Én vagyok, mutasd")
        shot("frequency-target")
        tap("Elrejtem a célt")
        shot("frequency-guess")
        tap("Ez a tippünk")
        shot("frequency-reveal")
    }

    @Test
    fun rather() {
        seat()
        start("would-you-rather")
        repeat(4) { voter ->
            tap("Én vagyok, mutasd")
            if (voter == 0) shot("rather-choose")
            compose.onAllNodes(androidx.compose.ui.test.isSelectable())[voter % 2].performClick()
            compose.waitForIdle()
        }
        shot("rather-result")
    }

    @Test
    fun friending() {
        seat()
        start("speed-friending")
        tap("Üljetek össze, indul")
        shot("friending")
    }
}
