package hu.partygames.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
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

/** Walks every screen of one phone on a small display and measures it against the checklist. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class UiAuditTest {
    @get:Rule
    val compose = createComposeRule()

    private fun controller() = AppController(Language.HU) { name ->
        val assets = ApplicationProvider.getApplicationContext<android.app.Application>().assets
        Decks.parse(assets.open("decks/$name.json").bufferedReader().use { it.readText() })
    }

    private var shown by mutableStateOf(controller())

    private fun show(name: String, prepare: AppController.() -> Unit) {
        val next = controller().apply(prepare)
        compose.runOnUiThread {
            shown = next
            Snapshot.sendApplyNotifications()
        }
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(SETTLE)
        compose.audit(name, DENSITY)
    }

    @Test
    fun everyScreen() {
        compose.mainClock.autoAdvance = false
        compose.setContent { key(shown) { PartyApp(shown, StillPlatform) } }
        Screen.entries.filter { it != Screen.PLAYING && it != Screen.RESULTS }.forEach { screen ->
            show("menu-$screen") { goTo(screen) }
        }
        shown.games.forEach { entry ->
            val count = listOf(2, 3, 4, 5, 6, 8).firstOrNull { it >= entry.minPlayers } ?: return@forEach
            val table: AppController.() -> Unit = {
                drafts.clear()
                drafts.addAll(NAMES.take(count).map { PlayerDraft(it, Language.HU) })
                adultsConfirmed = true
                choose(games.first { it.id == entry.id })
            }
            show("setup-${entry.id}") {
                table()
                goTo(Screen.GAME_SETUP)
            }
            show("playing-${entry.id}") {
                table()
                startGame()
            }
            NEXT.firstOrNull { compose.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }?.let {
                compose.onAllNodesWithText(it).onFirst().performClick()
                compose.mainClock.advanceTimeBy(SETTLE)
                compose.audit("next-${entry.id}", DENSITY)
            }
        }
    }

    private companion object {
        const val SETTLE = 1_000L
        const val DENSITY = 2f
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
