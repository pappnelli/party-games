package hu.partygames.app

import android.os.Looper
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import hu.partygames.core.content.Card
import hu.partygames.core.content.Decks
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.net.ClientMessage
import hu.partygames.core.net.GameSnapshot
import hu.partygames.core.net.Seat
import hu.partygames.games.online.OnlineCatalog
import hu.partygames.server.partyHub
import hu.partygames.server.partyServer
import hu.partygames.ui.app.AppController
import hu.partygames.ui.app.PartyApp
import hu.partygames.ui.app.PlayerDraft
import hu.partygames.ui.app.Screen
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import java.net.ServerSocket
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * The games over several phones, step by step, on a small phone with the letters as large as Android sets
 * them. One phone holds every seat, so it shows what a player sees. The pictures land in build/screenshots/net.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class OnlineLargeFontScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Before
    fun largeLetters() = RuntimeEnvironment.setFontScale(2.0f)

    private fun deck(name: String): List<Card> {
        val assets = ApplicationProvider.getApplicationContext<android.app.Application>().assets
        return Decks.parse(assets.open("decks/$name.json").bufferedReader().use { it.readText() })
    }

    @Test
    fun everyOnlineGame() {
        val port = ServerSocket(0).use { it.localPort }
        val server = embeddedServer(CIO, port = port, host = "127.0.0.1") { partyServer(partyHub(::deck)) }
        server.start()
        val controller = AppController(Language.HU, ::deck)
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent { PartyApp(controller, StillPlatform) }
            val online = controller.online
            compose.runOnUiThread {
                controller.goTo(Screen.ONLINE)
                online.address = "127.0.0.1:$port"
                controller.drafts.clear()
                controller.drafts.addAll(NAMES.map { PlayerDraft(it, Language.HU) })
                online.create(NAMES.map { Seat(it, Language.HU) })
            }
            check(waitFor(FIRST) { online.client.state.value.room != null }) { "no room" }
            settle()
            compose.onRoot().captureRoboImage("build/screenshots/net/lobby.png")
            val stuck = OnlineCatalog.map { it.id }.filterNot { play(controller, it) }
            assertEquals("did not start", emptyList<String>(), stuck)
        } finally {
            compose.runOnUiThread { controller.online.leave() }
            server.stop(0, 0)
        }
    }

    /** False if the server did not start the game. */
    private fun play(controller: AppController, id: String): Boolean {
        val client = controller.online.client
        fun game() = client.state.value.room?.game?.takeIf { it.game == id }
        send(controller, ClientMessage.Start(id, PartyProfile()))
        if (!waitFor { game() != null }) return false
        var step = 1
        while (step <= STEPS && capture(controller, id, step, game())) step++
        send(controller, ClientMessage.EndGame)
        waitFor { client.state.value.room?.game == null }
        return true
    }

    /** One picture of the game as it stands; true if the game then moved on to something new. */
    private fun capture(controller: AppController, id: String, step: Int, before: GameSnapshot?): Boolean {
        settle()
        if (compose.onAllNodesWithText(HANDOVER).fetchSemanticsNodes().isNotEmpty()) {
            compose.onAllNodesWithText(HANDOVER).onFirst().performClick()
            settle()
        }
        compose.onRoot().captureRoboImage("build/screenshots/net/$id-$step.png")
        compose.audit("online-$id-$step", compose.density.density)
        if (before == null) return false
        moveOn(controller, before)
        return waitFor { controller.online.client.state.value.room?.game?.shared != before.shared }
    }

    /** Everybody answers, which leads to the screens with the most on them; failing that the host moves on. */
    private fun moveOn(controller: AppController, game: GameSnapshot) {
        val shared = game.shared.jsonObject
        val phase = shared["phase"]?.jsonPrimitive?.content
        val expected = game.seats.keys.filter { id ->
            shared["expected"]?.jsonArray?.any { it.text == id.value } !=
                false
        }
        val before = controller.online.client.state.value.room?.game?.shared
        expected.forEach { player ->
            val view = game.seats.getValue(player).jsonObject
            val action = when {
                phase == "ANSWER" -> action("answer", player.value) { put("text", "$ANSWER ${player.value}") }

                phase == "VOTE" -> action("vote", player.value) { put("option", 0) }

                phase != null -> null

                else -> reply(view["task"] as? JsonObject)?.let { values ->
                    action("send", player.value) { put("values", JsonArray(values.map(::JsonPrimitive))) }
                }
            }
            if (action != null) send(controller, ClientMessage.Act(action))
        }
        if (!waitFor(SHORT) { controller.online.client.state.value.room?.game?.shared?.step() != before?.step() }) {
            val push = if (phase == "REVEAL" || shared["resting"]?.text == "true") "next" else "close"
            send(controller, ClientMessage.Act(buildJsonObject { put("type", push) }))
        }
    }

    private fun kotlinx.serialization.json.JsonElement.step(): String =
        listOf("step", "phase", "round").joinToString { jsonObject[it]?.toString().orEmpty() }

    private val kotlinx.serialization.json.JsonElement.text: String get() = jsonPrimitive.content

    private fun action(type: String, player: String, more: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit) =
        buildJsonObject {
            put("type", type)
            put("player", player)
            more()
        }

    private fun reply(task: JsonObject?): List<String>? = when (task?.get("type")?.text) {
        "write" -> task.getValue("fields").jsonArray.map { ANSWER }
        "pick" -> List(task["count"]?.jsonPrimitive?.int ?: 1) { it.toString() }
        "rate" -> listOf(task.getValue("min").text)
        "colour", "buzz" -> listOf("0")
        "photo" -> listOf("skip")
        else -> null
    }

    private fun send(controller: AppController, message: ClientMessage) {
        compose.runOnUiThread { controller.online.client.send(message) }
        // The server drops a device that talks too fast.
        waitFor(PAUSE) { false }
    }

    private fun settle() {
        waitFor(SHORT) { false }
        compose.mainClock.advanceTimeBy(1_000)
    }

    /** The connection lives on the main looper and the server on real threads, so both get time. */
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
        /** The build server only checks that every game starts and shows; all the steps take minutes. */
        val STEPS = if (System.getenv("CI") == null) 5 else 1
        const val PAUSE = 70L
        const val SHORT = 250L
        const val LONG = 5_000L

        /** The first connection also starts the server, slow when the whole suite loads the machine. */
        const val FIRST = 30_000L
        const val HANDOVER = "Én vagyok, mutasd"
        const val ANSWER = "egy meglehetősen hosszú válasz a próbához"
        val NAMES = listOf("Annamária", "Béla", "Cecília", "Dániel", "Gabriella")
    }
}
