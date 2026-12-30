package hu.partygames.app

import android.os.Looper
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import hu.partygames.core.content.Decks
import hu.partygames.core.model.Language
import hu.partygames.core.model.SavedSetup
import hu.partygames.core.net.ClientMessage
import hu.partygames.core.net.NetError
import hu.partygames.core.net.RoomClient
import hu.partygames.core.net.Seat
import hu.partygames.server.partyHub
import hu.partygames.server.partyServer
import hu.partygames.ui.app.AppController
import hu.partygames.ui.app.PartyApp
import hu.partygames.ui.app.PlayerDraft
import hu.partygames.ui.app.Screen
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import java.net.ServerSocket
import kotlinx.coroutines.MainScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The room and the list of names are one: whoever comes in with a phone of their own is one of the party. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class RoomFlowTest {
    @get:Rule
    val compose = createComposeRule()

    private fun controller() = AppController(Language.HU) { name ->
        val assets = ApplicationProvider.getApplicationContext<android.app.Application>().assets
        Decks.parse(assets.open("decks/$name.json").bufferedReader().use { it.readText() })
    }

    private fun shot(name: String) = captureScreenRoboImage("build/screenshots/room/$name.png")

    private fun withServer(test: (String) -> Unit) {
        val port = ServerSocket(0).use { it.localPort }
        val decks = { name: String ->
            val assets = ApplicationProvider.getApplicationContext<android.app.Application>().assets
            Decks.parse(assets.open("decks/$name.json").bufferedReader().use { it.readText() })
        }
        val server = embeddedServer(CIO, port = port, host = "127.0.0.1") { partyServer(partyHub(decks)) }
        server.start()
        try {
            test("127.0.0.1:$port")
        } finally {
            server.stop(0, 0)
        }
    }

    private fun show(controller: AppController, address: String) {
        compose.mainClock.autoAdvance = false
        compose.setContent { PartyApp(controller, StillPlatform) }
        compose.mainClock.advanceTimeBy(500)
        // The party's own server stands in for the one on the internet.
        compose.runOnUiThread { controller.online.hosted = address }
    }

    private fun await(what: String, done: () -> Boolean) {
        val end = System.nanoTime() + 15_000_000_000
        do {
            check(System.nanoTime() < end) { what }
            Snapshot.sendApplyNotifications()
            shadowOf(Looper.getMainLooper()).idle()
            compose.mainClock.advanceTimeByFrame()
            Thread.sleep(5)
        } while (!done())
        compose.mainClock.advanceTimeBy(500)
    }

    private fun guest(address: String, code: String, name: String) = RoomClient(MainScope()).also {
        compose.runOnUiThread { it.connect(address, ClientMessage.Join(code, listOf(Seat(name, Language.HU)))) }
    }

    @Test
    fun guestsJoinTheListAndGamesStartFromTheMenu() = withServer { address ->
        val controller = controller()
        controller.adultsConfirmed = true
        controller.drafts.clear()
        controller.drafts.addAll(listOf("Dóri", "Bence").map { PlayerDraft(it, Language.HU) })
        controller.goTo(Screen.PARTY)
        show(controller, address)
        val online = controller.online

        compose.onNodeWithText("Szobát nyitok").performScrollTo().performClick()
        await("no room") { online.inRoom && online.members.size == 2 }
        assertEquals(Screen.PARTY, controller.screen)
        val code = online.lastRoom!!.code

        // Lili is new; Bence was on the list and now has a phone of his own.
        val lili = guest(address, code, "Lili")
        await("Lili is missing") { controller.company.map { it.name } == listOf("Dóri", "Bence", "Lili") }
        val bence = guest(address, code, "bence")
        await("Bence is there twice") { controller.company.map { it.name } == listOf("Dóri", "Lili", "bence") }
        await("the room did not hear") { online.members.map { it.player.name } == listOf("Dóri", "Lili", "bence") }
        shot("party-with-guests")

        // A name written down later reaches the room too.
        compose.runOnUiThread { controller.drafts.add(PlayerDraft("Kristóf", Language.HU)) }
        await("Kristóf is missing") { lili.state.value.room?.members?.size == 4 }

        // One phone: everybody of the list plays.
        compose.runOnUiThread { controller.choose(controller.games.first { it.id == "never-have-i-ever" }) }
        assertEquals(4, controller.players.size)
        await("setup") { controller.screen == Screen.GAME_SETUP }
        shot("setup-in-room")

        // Several phones: it starts from the same page, and afterwards the list of games is back.
        compose.onNodeWithText("Játsszunk!").performClick()
        await("no game") { lili.state.value.room?.game != null && online.playing }
        assertEquals(Screen.ONLINE, controller.screen)
        compose.runOnUiThread { online.client.send(ClientMessage.EndGame) }
        await("still in the game") { controller.screen == Screen.HOME }
        assertTrue(online.inRoom)
        shot("home-in-room")

        compose.runOnUiThread { bence.part(ClientMessage.Leave) }
        await("Bence is still there") { controller.company.none { it.name == "bence" } }

        // Another room closes this one.
        compose.runOnUiThread { online.create(listOf(Seat("Dóri", Language.HU))) }
        await("the first room is still open") { lili.state.value.error == NetError.ROOM_CLOSED }
        await("no second room") { online.inRoom }
        assertTrue(online.lastRoom!!.code != code)
        assertEquals(listOf("Dóri", "Kristóf"), controller.company.map { it.name })

        compose.runOnUiThread { online.leave() }
        assertFalse(online.inRoom)
        assertNull(online.lastRoom)
    }

    @Test
    fun aGuestSeesTheListAndKeepsTheirOwnNames() = withServer { address ->
        val host = RoomClient(MainScope())
        val controller = controller()
        controller.drafts.clear()
        controller.drafts.addAll(listOf("Régi", "Társaság").map { PlayerDraft(it, Language.HU) })
        show(controller, address)
        compose.runOnUiThread { host.connect(address, ClientMessage.Create(listOf(Seat("Dóri", Language.HU)))) }
        await("no room") { host.state.value.welcome != null }
        compose.runOnUiThread {
            controller.online.address = address
            controller.online.code = host.state.value.welcome!!.code
            controller.online.seats[0] = PlayerDraft("Lili", Language.HU)
            controller.goTo(Screen.ONLINE)
            controller.online.join()
        }
        await("not in") { controller.online.visiting && controller.company.size == 2 }
        assertEquals(listOf("Lili", "Dóri"), controller.company.map { it.name })
        assertEquals(Screen.ONLINE, controller.screen)
        shot("guest-waiting")

        compose.runOnUiThread { host.part(ClientMessage.Close) }
        await("still in the room") { !controller.online.inRoom }
        assertEquals(listOf("Régi", "Társaság"), controller.company.map { it.name })
        compose.onNodeWithText("A szobát bezárták.").assertExists()
        assertNull(controller.online.lastRoom)
    }

    /** What an older version had saved: the address of a phone that no longer serves anybody. */
    @Test
    fun anOldAddressIsNotUsedAgain() {
        val controller = controller()
        val old = """{"language":"HU","serverAddress":"192.168.1.5:8080"}"""
        controller.restore(requireNotNull(SavedSetup.decode(old)))
        assertEquals("party-games-by-nelli.onrender.com", controller.online.address)
    }
}
