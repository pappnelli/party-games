package hu.partygames.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import hu.partygames.core.content.Decks
import hu.partygames.core.model.Language
import hu.partygames.ui.app.AppController
import hu.partygames.ui.app.PartyApp
import hu.partygames.ui.app.PartyPlatform
import hu.partygames.ui.app.PlayerDraft
import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Every few cards other figures of the game's theme come into the background. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xhdpi")
@OptIn(ExperimentalRoborazziApi::class)
class FiguresTest {
    @get:Rule
    val compose = createComposeRule()

    private fun advance(millis: Long, what: () -> Unit = {}) {
        compose.runOnUiThread {
            what()
            Snapshot.sendApplyNotifications()
        }
        compose.mainClock.advanceTimeBy(millis)
    }

    @Test
    fun theFiguresChange() {
        val controller = AppController(Language.HU) { name ->
            val assets = ApplicationProvider.getApplicationContext<android.app.Application>().assets
            Decks.parse(assets.open("decks/$name.json").bufferedReader().use { it.readText() })
        }
        controller.drafts.clear()
        controller.drafts.addAll(listOf("Dóri", "Bence").map { PlayerDraft(it, Language.HU) })
        val moving = object : PartyPlatform {
            override val systemReducedMotion = false
        }
        compose.mainClock.autoAdvance = false
        controller.choose(controller.games.first { it.id == "never-have-i-ever" })
        controller.startGame()
        compose.setContent { PartyApp(controller, moving) }
        val seen = (0..2).map { look ->
            advance(WHILE)
            if (look > 0) {
                repeat(CARDS) {
                    compose.onNodeWithText("Következő").performClick()
                    advance(WHILE)
                }
            }
            val file = File("build/screenshots/figures/$look.png")
            captureScreenRoboImage(file.path)
            BitmapFactory.decodeFile(file.path)
        }
        assertTrue(changed(seen[0], seen[1]) > MOST_ANIMATIONS)
        assertTrue(changed(seen[1], seen[2]) > MOST_ANIMATIONS)
    }

    /** The part of the pixels that became clearly different; a sheen on a button changes only a few. */
    private fun changed(before: Bitmap, after: Bitmap): Float {
        val spots = (0 until before.height step STEP).flatMap { y -> (0 until before.width step STEP).map { it to y } }
        return spots.count { (x, y) -> far(before.getPixel(x, y), after.getPixel(x, y)) } / spots.size.toFloat()
    }

    private fun far(one: Int, other: Int) =
        listOf(Color.red(one) - Color.red(other), Color.blue(one) - Color.blue(other)).any { abs(it) > VISIBLE }

    private companion object {
        const val WHILE = 3_000L
        const val CARDS = 3
        const val MOST_ANIMATIONS = 0.1f
        const val STEP = 8
        const val VISIBLE = 8
    }
}
