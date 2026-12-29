package hu.partygames.app

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import hu.partygames.core.content.Decks
import hu.partygames.core.model.Habit
import hu.partygames.core.model.Language
import hu.partygames.core.model.NightRecord
import hu.partygames.core.model.Player
import hu.partygames.core.model.Scoreboard
import hu.partygames.core.model.plusGame
import hu.partygames.ui.app.AppController
import hu.partygames.ui.app.PartyApp
import hu.partygames.ui.app.PlayerDraft
import hu.partygames.ui.app.Screen
import hu.partygames.ui.app.Tour
import hu.partygames.ui.app.aboutQuestions
import hu.partygames.ui.designsystem.City
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The main flow, the settings and the empty states, to hold beside the design. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h1200dp-xhdpi")
class Package1ScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private fun controller() = AppController(Language.HU) { name ->
        val assets = ApplicationProvider.getApplicationContext<android.app.Application>().assets
        Decks.parse(assets.open("decks/$name.json").bufferedReader().use { it.readText() })
    }

    private fun AppController.seat(vararg names: String) {
        drafts.clear()
        drafts.addAll(names.map { PlayerDraft(it, Language.HU) })
    }

    private fun AppController.play(id: String) {
        choose(games.first { it.id == id })
        startGame()
        finishGame()
    }

    private fun capture(name: String, prepare: AppController.() -> Unit) {
        val controller = controller().apply(prepare)
        captureRoboImage("build/screenshots/p1/$name.png") { PartyApp(controller, StillPlatform) }
    }

    /** The home page has to be readable in front of every city. */
    @Test
    fun homeInEveryCity() {
        City.entries.forEach { city ->
            capture("home-${city.name.lowercase()}") { tour = Tour(listOf(city)) }
        }
    }

    /** Six games with different winners, and more to drink towards the end. */
    private fun longNight(players: List<Player>): Map<String, NightRecord> {
        val games = listOf("bomb", "spy", "quiz", "bomb", "kings-cup", "five-seconds")
        val points = listOf("3012", "0201", "4010", "3100", "5020", "2030")
        val sips = listOf("0120", "0210", "1101", "0321", "0632", "0411")
        fun of(row: String) = players.mapIndexed { index, player -> player.id to row[index].digitToInt() }.toMap()
        return games.indices.fold(emptyMap()) { night, game ->
            night.plusGame(games[game], players, Scoreboard(sips = of(sips[game])), of(points[game]))
        }
    }

    @Test
    fun screens() {
        val names = arrayOf("Dóri", "Bence", "Kristóf", "Lili")
        capture("settings") { goTo(Screen.SETTINGS) }
        capture("language") { firstRun() }
        capture("welcome") {
            firstRun()
            goTo(Screen.WELCOME)
        }
        capture("help") { goTo(Screen.HELP) }
        capture("chaos") {
            chaos.on = true
            chaos.own.add("Csak bal kézzel ihatsz.")
            goTo(Screen.CHAOS)
        }
        capture("decks-empty") { goTo(Screen.DECKS) }
        capture("awards-empty") { goTo(Screen.AWARDS) }
        capture("mix") {
            seat(*names)
            offerMix()
        }
        capture("results") {
            seat(*names)
            play("never-have-i-ever")
        }
        capture("awards") {
            seat(*names)
            play("never-have-i-ever")
            goTo(Screen.AWARDS)
        }
        capture("room") { goTo(Screen.ONLINE) }
        evening(names)
        // Tall enough to see the whole page at once.
        RuntimeEnvironment.setQualifiers("+h2600dp")
        capture("awards-long") {
            seat(*names)
            evening.night = longNight(players)
            evening.close()
            goTo(Screen.AWARDS)
        }
        RuntimeEnvironment.setQualifiers("+h1200dp")
        capture("setup-bomb") {
            seat(*names)
            choose(games.first { it.id == "bomb" })
            goTo(Screen.GAME_SETUP)
        }
    }

    /** The evening from its first page to the last. */
    private fun evening(names: Array<String>) {
        capture("evening-names") {
            seat(*names)
            goTo(Screen.PARTY)
        }
        capture("evening-home") {
            seat(*names)
            evening.night = longNight(players)
        }
        capture("evening-standings") {
            seat(*names)
            evening.night = longNight(players)
            goTo(Screen.AWARDS)
        }
        capture("evening-next") {
            seat(*names)
            tastes.habits = mapOf("spy" to Habit(started = 3, finished = 3, again = 2))
            evening.night = longNight(players)
            goTo(Screen.NEXT)
        }
        capture("evening-closed") {
            seat(*names)
            evening.night = longNight(players)
            evening.close()
        }
        capture("evening-past") {
            seat(*names)
            repeat(2) {
                play("never-have-i-ever")
                evening.fresh()
            }
            goTo(Screen.PAST)
        }
        capture("evening-about") {
            seat(*names)
            drafts[0] = drafts[0].copy(facts = aboutQuestions().associate { it.key to "Hawaii pizza" })
            goTo(Screen.ABOUT)
        }
        capture("evening-teams") {
            seat(*names)
            evening.night = longNight(players)
            evening.teams = names.withIndex().associate { it.value to it.index % 2 }
            goTo(Screen.AWARDS)
        }
        capture("setup-teams") {
            seat(*names)
            choose(games.first { it.id == "cup-night" })
            evening.teams = names.withIndex().associate { it.value to it.index % 2 }
        }
        capture("evening-resting") {
            seat("Dóri", "Bence", "Kristóf", "Lili")
            choose(games.first { it.id == "activity" })
            drafts[3] = drafts[3].copy(resting = true)
        }
    }

    @Test
    @OptIn(ExperimentalRoborazziApi::class)
    fun dialogsAndTaps() {
        val controller = controller().apply {
            choose(games.first { it.id == "spy" })
            seat("Dóri", "Bence")
        }
        compose.setContent { PartyApp(controller, StillPlatform) }
        compose.onNodeWithText("Kém. Ennyi játékos kell", substring = true).performClick()
        compose.waitForIdle()
        captureScreenRoboImage("build/screenshots/p1/few-players.png")

        compose.runOnUiThread {
            controller.seat("Dóri", "Bence", "Kristóf", "Lili")
            controller.profile = controller.profile.copy(drinking = 2)
            controller.choose(controller.games.first { it.id == "paranoia" })
            controller.goTo(Screen.GAME_SETUP)
        }
        compose.waitForIdle()
        compose.onNodeWithText("Játsszunk!").performClick()
        compose.waitForIdle()
        captureScreenRoboImage("build/screenshots/p1/dialog-adults.png")
        compose.onNodeWithText("Igen, mind elmúltunk 18").performClick()
        compose.waitForIdle()
        captureScreenRoboImage("build/screenshots/p1/handover.png")
        compose.onNodeWithContentDescription("Játék vége").performClick()
        compose.waitForIdle()
        captureScreenRoboImage("build/screenshots/p1/dialog-exit.png")
    }
}
