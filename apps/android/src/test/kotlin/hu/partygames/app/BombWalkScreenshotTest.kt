package hu.partygames.app

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import hu.partygames.core.content.Decks
import hu.partygames.core.model.Language
import hu.partygames.ui.app.AppController
import hu.partygames.ui.app.PartyApp
import hu.partygames.ui.app.PartyPlatform
import hu.partygames.ui.app.PlayerDraft
import hu.partygames.ui.app.Screen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The way through one game on a phone of ordinary size: home, setup, play, the bang, leaving, results. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class BombWalkScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val controller = AppController(Language.HU) { name ->
        val assets = ApplicationProvider.getApplicationContext<android.app.Application>().assets
        Decks.parse(assets.open("decks/$name.json").bufferedReader().use { it.readText() })
    }

    private fun tap(text: String) {
        compose.onNodeWithText(text).performClick()
        compose.runOnUiThread { Snapshot.sendApplyNotifications() }
        compose.mainClock.advanceTimeBy(STEP)
    }

    private fun leave() {
        compose.onNodeWithContentDescription("Játék vége").performClick()
        change { }
    }

    /** With a stopped clock nobody else tells the screen that something changed. */
    private fun change(what: AppController.() -> Unit) {
        compose.runOnUiThread {
            controller.what()
            Snapshot.sendApplyNotifications()
        }
        compose.mainClock.advanceTimeBy(STEP)
    }

    private fun shot(name: String) = captureScreenRoboImage("build/screenshots/bomb/$name.png")

    @Test
    fun walk() {
        controller.adultsConfirmed = true
        controller.drafts.clear()
        controller.drafts.addAll(listOf("Dóri", "Bence", "Kristóf", "Lili").map { PlayerDraft(it, Language.HU) })
        // The fuse runs on the same clock, so it only burns when it is told to.
        compose.mainClock.autoAdvance = false
        compose.setContent { PartyApp(controller, StillPlatform) }
        compose.mainClock.advanceTimeBy(STEP)
        shot("1-home")
        change {
            // Without names the game asks for them first.
            val names = drafts.toList()
            drafts.clear()
            choose(games.first { it.id == "bomb" })
            drafts.addAll(names)
        }
        shot("2-players")
        tap("Tovább")
        shot("3-setup")
        compose.onRoot().performTouchInput { swipeUp(startY = centerY, endY = top) }
        change { }
        tap("Csavarok")
        shot("4-twists")
        tap("Kész")
        tap("Játsszunk!")
        shot("5-ready")
        tap("Gyújtsd meg!")
        shot("6-ticking")
        leave()
        shot("7-leave")
        tap("Maradunk")
        compose.mainClock.advanceTimeBy(LONGEST_FUSE)
        shot("8-boom")
        leave()
        tap("Jöhet az eredmény")
        shot("9-results")
    }

    /** The app greets once, then the home page is there. */
    @Test
    fun opening() {
        val greeting = object : PartyPlatform {
            override val opening = true
            override val systemReducedMotion = false
        }
        compose.mainClock.autoAdvance = false
        compose.setContent { PartyApp(controller, greeting) }
        compose.mainClock.advanceTimeBy(STEP * 2)
        shot("opening")
        assertEquals(2, compose.onAllNodesWithText("Party Games").fetchSemanticsNodes().size)
        // The tap belongs to the greeting, not to the button behind it.
        compose.onAllNodesWithText("Buli indítása").onLast().performClick()
        compose.mainClock.advanceTimeBy(STEP * 2)
        assertEquals(Screen.HOME, controller.screen)
        assertEquals(1, compose.onAllNodesWithText("Party Games").fetchSemanticsNodes().size)
    }

    /** Teams put together for one game, kept for the evening, and the same game on everybody's own phone. */
    @Test
    fun teams() {
        controller.adultsConfirmed = true
        controller.drafts.clear()
        controller.drafts.addAll(listOf("Dóri", "Bence", "Kristóf", "Lili").map { PlayerDraft(it, Language.HU) })
        compose.mainClock.autoAdvance = false
        controller.choose(controller.games.first { it.id == "cup-night" })
        compose.setContent { PartyApp(controller, StillPlatform) }
        compose.mainClock.advanceTimeBy(STEP)
        tap("Csapatok")
        compose.onAllNodesWithText("2").onLast().performClick()
        change { }
        shot("teams-open")
        assertEquals(4, controller.evening.teamsOnce?.size)
        tap("Végig ezek a csapatok")
        assertEquals(controller.evening.teamsOnce, controller.evening.teams)
        tap("Mindenki a sajátján")
        shot("teams-apart")
        // The room is opened right there, with the names already written down.
        compose.onNodeWithText("Szobát nyitok").assertExists()
    }

    /** Two people answer the questions about themselves, and their answers are kept. */
    @Test
    fun aboutUs() {
        controller.adultsConfirmed = true
        controller.drafts.clear()
        controller.drafts.addAll(listOf("Dóri", "Bence").map { PlayerDraft(it, Language.HU) })
        compose.mainClock.autoAdvance = false
        controller.goTo(Screen.ABOUT)
        compose.setContent { PartyApp(controller, StillPlatform) }
        compose.mainClock.advanceTimeBy(STEP)
        tap("Dóri jön")
        compose.onNodeWithText("Csak Dóri nézze!").assertExists()
        shot("about-writing")
        compose.onAllNodes(hasSetTextAction())[0].performTextInput("Hawaii pizza")
        tap("Kész")
        compose.onNodeWithText("Bence jön").assertExists()
        assertEquals(listOf("Hawaii pizza"), controller.drafts[0].facts.values.toList())
    }

    private companion object {
        const val STEP = 500L
        const val LONGEST_FUSE = 120_000L
    }
}
