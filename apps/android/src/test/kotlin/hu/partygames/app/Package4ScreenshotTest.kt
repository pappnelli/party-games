package hu.partygames.app

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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

/** The games with secret roles, to hold beside H01–H05 and H07–H13. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h1100dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class Package4ScreenshotTest {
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

    private fun shot(name: String) = captureScreenRoboImage("build/screenshots/p4/$name.png")

    private fun seat() {
        controller.drafts.clear()
        controller.drafts.addAll(
            listOf("Dóri", "Bence", "Kristóf", "Lili", "Ármin", "Zsófi").map {
                PlayerDraft(it, Language.HU)
            },
        )
        compose.setContent { PartyApp(controller, StillPlatform) }
    }

    /** Looks at one player's secret and hides it again. */
    private fun peek(name: String?) {
        tap("Én vagyok, mutasd")
        name?.let(::shot)
        tap("Láttam, elrejtem")
    }

    @Test
    fun chameleon() {
        seat()
        start("chameleon")
        shot("chameleon-pass")
        peek("chameleon-secret")
        repeat(5) { peek(null) }
        shot("chameleon-talk")
        tap("Szavazzunk")
        shot("chameleon-vote")
        tap("Lili")
        shot("chameleon-after-vote")
    }

    @Test
    fun lifeboat() {
        seat()
        start("lifeboat")
        shot("lifeboat-scenario")
        tap("Kezdjük")
        shot("lifeboat-speech")
        repeat(6) { tap("Következő beszélő") }
        shot("lifeboat-vote")
    }

    @Test
    fun insider() {
        seat()
        start("insider")
        peek("insider-role")
        repeat(5) { peek(null) }
        shot("insider-questions")
        tap("Kitaláltuk!")
        shot("insider-vote")
        // The master cannot be accused, and who that is changes from run to run.
        val lili = compose.onAllNodesWithText("Lili").fetchSemanticsNodes()
        tap(if (lili.isEmpty()) "Bence" else "Lili")
        shot("insider-result")
    }

    @Test
    fun spy() {
        seat()
        start("spy")
        peek("spy-role")
        repeat(5) { peek(null) }
        shot("spy-talk")
        tap("Szavazzunk")
        tap("Lili")
        shot("spy-after-vote")
    }

    @Test
    fun murderer() {
        seat()
        start("murderer")
        peek("murderer-role")
        repeat(5) { peek(null) }
        shot("murderer-night")
    }

    @Test
    fun alibi() {
        seat()
        start("alibi")
        shot("alibi-case")
        tap("Egyeztethettek")
        shot("alibi-prepare")
        tap("Kezdődjön a kihallgatás")
        shot("alibi-question")
        var asked = 1
        while (compose.onAllNodesWithText("Válaszolt", substring = true).fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithText("Válaszolt", substring = true).performClick()
            compose.waitForIdle()
            check(asked++ < 40)
        }
        shot("alibi-judge")
        tap("Ítélet")
        shot("alibi-result")
    }
}
