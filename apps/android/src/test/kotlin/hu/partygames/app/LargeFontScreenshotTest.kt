package hu.partygames.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import hu.partygames.core.content.Decks
import hu.partygames.core.model.Language
import hu.partygames.ui.app.AppController
import hu.partygames.ui.app.PartyApp
import hu.partygames.ui.app.PlayerDraft
import hu.partygames.ui.app.Screen
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** A small phone with the letters as large as Android sets them: nothing may be squeezed out. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class LargeFontScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Before
    fun largeLetters() = RuntimeEnvironment.setFontScale(2.0f)

    private fun controller() = AppController(Language.HU) { name ->
        val assets = ApplicationProvider.getApplicationContext<android.app.Application>().assets
        Decks.parse(assets.open("decks/$name.json").bufferedReader().use { it.readText() })
    }

    private fun capture(name: String, prepare: AppController.() -> Unit = {}) {
        val controller = controller().apply(prepare)
        captureRoboImage("build/screenshots/large/$name.png") { PartyApp(controller, StillPlatform) }
    }

    @Test
    fun menus() {
        capture("home")
        capture("party") { goTo(Screen.PARTY) }
        capture("online") { goTo(Screen.ONLINE) }
    }

    /** Each game, one tap further than its first screen, where the text is. */
    @Test
    fun everyGameStarts() {
        var shown by mutableStateOf(controller())
        compose.mainClock.autoAdvance = false
        compose.setContent { key(shown) { PartyApp(shown, StillPlatform) } }
        shown.games.forEach { entry ->
            val count = listOf(2, 3, 4, 5, 6, 8).firstOrNull { it >= entry.minPlayers } ?: return@forEach
            val next = controller().apply {
                drafts.clear()
                drafts.addAll(NAMES.take(count).map { PlayerDraft(it, Language.HU) })
                adultsConfirmed = true
                choose(games.first { it.id == entry.id })
                startGame()
            }
            compose.runOnUiThread {
                shown = next
                Snapshot.sendApplyNotifications()
            }
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(SETTLE)
            NEXT.firstOrNull { compose.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }?.let {
                compose.onAllNodesWithText(it).onFirst().performClick()
                compose.mainClock.advanceTimeBy(SETTLE)
            }
            compose.onRoot().captureRoboImage("build/screenshots/large/playing-${entry.id}.png")
        }
    }

    private companion object {
        const val SETTLE = 1_000L
        val NEXT = listOf(
            "Én vagyok, mutasd",
            "Indulhat",
            "Mutasd és indítsd",
            "Mutasd a szót",
            "Kezdjük",
            "Gyújtsd meg!",
            "Indulhat a vita",
            "Mutasd a megoldást",
            "Üljetek össze, indul",
            "Húzz lapot",
            "Felelek",
        )
        val NAMES = listOf("Annamária", "Béla", "Cecília", "Dániel", "Emma", "Ferenc", "Gabriella", "Hanna")
    }
}
