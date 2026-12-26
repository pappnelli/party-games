package hu.partygames.app

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import hu.partygames.core.content.Decks
import hu.partygames.core.model.Language
import hu.partygames.core.model.OwnCard
import hu.partygames.core.model.OwnPack
import hu.partygames.ui.app.AppController
import hu.partygames.ui.app.PartyApp
import hu.partygames.ui.app.PlayerDraft
import hu.partygames.ui.app.Screen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Marked cards and the undo offer: kept with the rest of the setup, and visible on screen. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AdoptedTest {
    @get:Rule
    val compose = createComposeRule()

    private fun controller() = AppController(Language.HU) { name ->
        val assets = ApplicationProvider.getApplicationContext<android.app.Application>().assets
        Decks.parse(assets.open("decks/$name.json").bufferedReader().use { it.readText() })
    }

    @Test
    fun aCardIsRecognisedWhereverItShows() {
        val bad = controller().badCards
        val name = "quiz"
        val assets = ApplicationProvider.getApplicationContext<android.app.Application>().assets
        val card = Decks.parse(assets.open("decks/$name.json").bufferedReader().use { it.readText() }).first()
        assertEquals(card.text.hu, bad.find(card.text.hu.substringBefore('|')))
        assertEquals(null, bad.find("Várunk még…"))
    }

    @Test
    fun markedCardsAreSaved() {
        val first = controller().apply { badCards.toggle("Rossz mondat") }
        val second = controller().apply { restore(first.snapshot()) }
        assertEquals(listOf("Rossz mondat"), second.badCards.texts.toList())
    }

    @Test
    fun homeWithMarksAndUndo() {
        val controller = controller().apply {
            badCards.toggle("Rossz mondat")
            library.load(listOf(OwnPack("p", "Belső poénok", "quiz", listOf(OwnCard("Ki?|A|B|C|D")))), emptyList())
            goTo(Screen.HOME)
            undo.offer("Belső poénok") {}
        }
        captureRoboImage("build/screenshots/adopted-home.png") { PartyApp(controller) }
    }

    @Test
    fun aCardInGameCanBeMarked() {
        val controller = controller().apply {
            drafts.clear()
            drafts.addAll(listOf("Anna", "Béla", "Cili").map { PlayerDraft(it, Language.HU) })
            adultsConfirmed = true
            choose(games.first { it.id == "never-have-i-ever" })
            startGame()
        }
        captureRoboImage("build/screenshots/adopted-playing.png") { PartyApp(controller) }
    }

    /** On the card table the card comes up after the hand-over; the button must work there too. */
    @Test
    fun aTableGameCardCanBeMarkedToo() {
        val controller = controller()
        compose.setContent { PartyApp(controller) }
        for ((index, id) in listOf("dark-humour", "red-flags", "out-of-context").withIndex()) {
            compose.runOnUiThread {
                controller.drafts.clear()
                controller.drafts.addAll(listOf("Anna", "Béla", "Cili", "Dani").map { PlayerDraft(it, Language.HU) })
                controller.adultsConfirmed = true
                controller.choose(controller.games.first { it.id == id })
                controller.startGame()
            }
            compose.onNodeWithText("Én vagyok, mutasd").performClick()
            // Where the cards are the choices themselves, they are listed first.
            if (compose.onAllNodesWithText("Rossz lap?", ignoreCase = true).fetchSemanticsNodes().isEmpty()) {
                compose.onNodeWithText("Rossz lap van köztük?", ignoreCase = true).performScrollTo().performClick()
            }
            compose.onAllNodesWithText("Rossz lap?", ignoreCase = true)[0].performScrollTo().performClick()
            compose.waitForIdle()
            assertEquals(id, index + 1, controller.badCards.texts.size)
        }
    }
}
