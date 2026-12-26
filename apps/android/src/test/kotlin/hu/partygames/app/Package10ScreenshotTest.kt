package hu.partygames.app

import android.os.Looper
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import hu.partygames.core.content.Card
import hu.partygames.core.content.Decks
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.net.ClientMessage
import hu.partygames.games.online.PromptAction
import hu.partygames.games.online.table.TableAction
import hu.partygames.server.partyHub
import hu.partygames.server.partyServer
import hu.partygames.ui.app.AppController
import hu.partygames.ui.app.BrowserApp
import hu.partygames.ui.app.PlayerDraft
import hu.partygames.ui.app.Screen
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import java.net.ServerSocket
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The wide browser and the TV, to hold beside N01, N07, N08 and M05. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w1440dp-h900dp-mdpi")
class Package10ScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private fun deck(name: String): List<Card> {
        val assets = ApplicationProvider.getApplicationContext<android.app.Application>().assets
        return Decks.parse(assets.open("decks/$name.json").bufferedReader().use { it.readText() })
    }

    private fun show(controller: AppController) {
        compose.mainClock.autoAdvance = false
        compose.setContent { BrowserApp(controller, StillPlatform) }
        compose.mainClock.advanceTimeBy(1_000)
    }

    private fun shot(name: String) = compose.onRoot().captureRoboImage("build/screenshots/p10/$name.png")

    @Test
    fun wideHome() {
        show(AppController(Language.HU, ::deck))
        shot("web-home")
    }

    @Test
    fun wideSetup() {
        val controller = AppController(Language.HU, ::deck)
        controller.goTo(Screen.PARTY)
        show(controller)
        shot("web-players")
    }

    @Test
    fun television() {
        val port = ServerSocket(0).use { it.localPort }
        val server = embeddedServer(CIO, port = port, host = "127.0.0.1") { partyServer(partyHub(::deck)) }
        server.start()
        val host = AppController(Language.HU, ::deck)
        val tv = AppController(Language.HU, ::deck)
        try {
            tv.online.screenOnly = true
            show(tv)
            compose.runOnUiThread {
                host.online.address = "127.0.0.1:$port"
                host.online.seats.clear()
                host.online.seats.addAll(
                    listOf("Dóri", "Bence", "Kristóf", "Lili").map {
                        PlayerDraft(it, Language.HU)
                    },
                )
                host.online.create()
            }
            check(waitFor { host.online.client.state.value.welcome != null }) { "no room" }
            compose.runOnUiThread {
                tv.online.address = "127.0.0.1:$port"
                tv.online.code = host.online.client.state.value.welcome?.code.orEmpty()
                tv.goTo(Screen.ONLINE)
                tv.online.watch()
            }
            check(waitFor { tv.online.client.state.value.room != null }) { "no TV" }
            settle()
            shot("tv-lobby")
            compose.runOnUiThread { host.online.client.send(ClientMessage.Start("bomb", PartyProfile())) }
            check(waitFor { tv.online.client.state.value.room?.game != null }) { "no game" }
            settle()
            shot("tv-bomb")
            compose.runOnUiThread { host.online.act(TableAction.End) }
            settle()
            shot("tv-end")
            compose.runOnUiThread { host.online.client.send(ClientMessage.EndGame) }
            check(waitFor { tv.online.client.state.value.room?.game == null }) { "still playing" }
            compose.runOnUiThread { host.online.client.send(ClientMessage.Start("herd", PartyProfile())) }
            check(waitFor { tv.online.client.state.value.room?.game != null }) { "no second game" }
            settle()
            shot("tv-question")
            compose.runOnUiThread { host.online.act(PromptAction.End) }
            settle()
            shot("tv-podium")
        } finally {
            compose.runOnUiThread {
                tv.online.leave()
                host.online.leave()
            }
            server.stop(0, 0)
        }
    }

    private fun settle() {
        waitFor(SETTLE) { false }
        compose.mainClock.advanceTimeBy(1_000)
    }

    private fun waitFor(millis: Long = LONG, done: () -> Boolean): Boolean {
        val end = System.nanoTime() + millis * 1_000_000
        do {
            shadowOf(Looper.getMainLooper()).idle()
            compose.mainClock.advanceTimeByFrame()
            if (done()) return true
            Thread.sleep(5)
        } while (System.nanoTime() < end)
        return false
    }

    private companion object {
        const val SETTLE = 600L
        const val LONG = 30_000L
    }
}
