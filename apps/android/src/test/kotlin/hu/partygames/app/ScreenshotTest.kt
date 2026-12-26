package hu.partygames.app

import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import hu.partygames.core.content.Decks
import hu.partygames.core.model.Language
import hu.partygames.core.model.OwnCard
import hu.partygames.core.model.OwnPack
import hu.partygames.core.model.RuleBundle
import hu.partygames.ui.app.AppController
import hu.partygames.ui.app.PartyApp
import hu.partygames.ui.app.PlayerDraft
import hu.partygames.ui.app.Screen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Draws the main screens without a device; the pictures land in build/screenshots. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    private fun controller() = AppController(Language.HU) { name ->
        val assets = ApplicationProvider.getApplicationContext<android.app.Application>().assets
        Decks.parse(assets.open("decks/$name.json").bufferedReader().use { it.readText() })
    }

    private fun capture(name: String, prepare: AppController.() -> Unit = {}) {
        val controller = controller().apply(prepare)
        captureRoboImage("build/screenshots/$name.png") { PartyApp(controller, StillPlatform) }
    }

    @Test
    fun home() = capture("home")

    @Test
    fun partySetup() = capture("party") { goTo(Screen.PARTY) }

    @Test
    fun joining() = capture("online") { goTo(Screen.ONLINE) }

    /** The screens of games that only exist on one phone or are new in it, tall enough to show everything. */
    @Test
    @Config(qualifiers = "w411dp-h1600dp-xhdpi")
    fun startedGames() {
        listOf("rummy", "canasta", "party-board").forEach { id ->
            capture("playing-$id") {
                drafts.clear()
                drafts.addAll(listOf("Anna", "Béla", "Cili", "Dani").map { PlayerDraft(it, Language.HU) })
                adultsConfirmed = true
                choose(games.first { it.id == id })
                startGame()
            }
        }
    }

    /** Writing own cards: the list, the editor and a setup screen with a saved rule set. */
    @Test
    @Config(qualifiers = "w411dp-h1600dp-xhdpi")
    fun ownContent() {
        val pack = OwnPack("p", "Belső poénok", "quiz", listOf(OwnCard("Ki késik mindig?|Anna|Béla|Cili|Dani")))
        val rules = RuleBundle("Peti-féle", "kings-cup")
        capture("own-decks") {
            library.load(listOf(pack), emptyList())
            goTo(Screen.DECKS)
        }
        capture("own-editor") {
            library.load(listOf(pack), emptyList())
            goTo(Screen.DECKS)
            library.editing = "p"
        }
        capture("own-rules") {
            library.load(emptyList(), listOf(rules))
            choose(games.first { it.id == "kings-cup" })
            goTo(Screen.GAME_SETUP)
        }
    }

    @Test
    fun everyGameSetsUp() {
        val names = listOf("Anna", "Béla", "Cili", "Dani", "Emma")
        controller().games.forEach { entry ->
            capture("setup-${entry.id}") {
                drafts.clear()
                drafts.addAll(names.map { PlayerDraft(it, Language.HU) })
                choose(entry)
                goTo(Screen.GAME_SETUP)
            }
        }
    }
}
