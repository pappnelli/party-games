package hu.partygames.app

import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import hu.partygames.core.content.Decks
import hu.partygames.core.model.Language
import hu.partygames.core.model.NightRecord
import hu.partygames.core.model.Player
import hu.partygames.core.model.Scoreboard
import hu.partygames.core.model.plusGame
import hu.partygames.ui.app.AppController
import hu.partygames.ui.app.BrowserApp
import hu.partygames.ui.app.PlayerDraft
import hu.partygames.ui.app.Screen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Every main page and a game of each kind in a wide browser window. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w1440dp-h900dp-mdpi")
class WideScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val shown = mutableStateOf(fresh())

    private fun fresh() = AppController(Language.HU) { name ->
        val assets = ApplicationProvider.getApplicationContext<android.app.Application>().assets
        Decks.parse(assets.open("decks/$name.json").bufferedReader().use { it.readText() })
    }.apply {
        adultsConfirmed = true
        drafts.clear()
        drafts.addAll(listOf("Dóri", "Bence", "Kristóf", "Lili").map { PlayerDraft(it, Language.HU) })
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

    private fun shot(name: String, prepare: AppController.() -> Unit) {
        val controller = fresh()
        compose.runOnUiThread {
            controller.prepare()
            shown.value = controller
            Snapshot.sendApplyNotifications()
        }
        repeat(FRAMES) { compose.mainClock.advanceTimeByFrame() }
        compose.mainClock.advanceTimeBy(1_000)
        compose.onRoot().captureRoboImage("build/screenshots/wide/$name.png")
    }

    @Test
    fun pages() {
        compose.mainClock.autoAdvance = false
        compose.setContent { key(shown.value) { BrowserApp(shown.value, StillPlatform) } }
        shot("home") { }
        shot("home-on") { evening.begin() }
        shot("party") { goTo(Screen.PARTY) }
        shot("standings") {
            evening.night = longNight(players)
            goTo(Screen.AWARDS)
        }
        shot("closed") {
            evening.night = longNight(players)
            evening.close()
            goTo(Screen.AWARDS)
        }
        shot("past") { goTo(Screen.PAST) }
        shot("next") {
            evening.begin()
            goTo(Screen.NEXT)
        }
        shot("mix") { offerMix() }
        shot("room") { goTo(Screen.ONLINE) }
        shot("about") { goTo(Screen.ABOUT) }
        shot("decks") { goTo(Screen.DECKS) }
        shot("settings") { goTo(Screen.SETTINGS) }
        shot("help") { goTo(Screen.HELP) }
        shot("rules") { goTo(Screen.CHAOS) }
    }

    /** A tablet or half a window: one column in the middle of the picture. */
    @Test
    @Config(qualifiers = "w800dp-h1000dp-mdpi")
    fun halfWindow() = narrower("800")

    @Test
    @Config(qualifiers = "w1100dp-h700dp-mdpi")
    fun smallLaptop() = narrower("1100")

    private fun narrower(width: String) {
        compose.mainClock.autoAdvance = false
        compose.setContent { key(shown.value) { BrowserApp(shown.value, StillPlatform) } }
        shot("home-$width") { }
        shot("party-$width") { goTo(Screen.PARTY) }
        shot("play-$width") {
            choose(games.first { it.id == "activity" })
            startGame()
        }
    }

    @Test
    fun games() {
        compose.mainClock.autoAdvance = false
        compose.setContent { key(shown.value) { BrowserApp(shown.value, StillPlatform) } }
        for (id in listOf("never-have-i-ever", "bomb", "activity", "kings-cup", "spy", "heads-up", "cup-night")) {
            shot("setup-$id") { choose(games.first { it.id == id }) }
            shot("play-$id") {
                choose(games.first { it.id == id })
                startGame()
            }
        }
    }

    private companion object {
        const val FRAMES = 3
    }
}
