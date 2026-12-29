package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import hu.partygames.ui.designsystem.LocalContentWidth
import hu.partygames.ui.designsystem.LocalRoomy
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyTheme

/** Readable from across the room. */
private const val TV_SCALE = 1.5f

/** From here on a browser window has room for the list of game families beside the game. */
private val WIDE_FROM = 1000.dp
private val FOUR_FROM = 1300.dp
private val PHONE_WIDTH = 600.dp
private val PAGE_WIDTH = 760.dp
private val SHELVES_WIDTH = 1200.dp
private val COLUMN_WIDTH = 640.dp

/** Shelves need room; a list of settings stretched over the whole window would be hard to follow. */
private fun widthOf(screen: Screen) = when (screen) {
    Screen.HOME -> SHELVES_WIDTH
    Screen.PLAYING, Screen.RESULTS, Screen.GAME_SETUP -> PAGE_WIDTH
    else -> COLUMN_WIDTH
}

/** The app in a browser: a column like a phone's, a TV picture, or on a wide window a sidebar and a page. */
@Composable
fun BrowserApp(controller: AppController, platform: PartyPlatform) {
    val density = LocalDensity.current
    val screenOnly = controller.online.screenOnly
    val scaled = if (screenOnly) Density(density.density * TV_SCALE, density.fontScale) else density
    val shelf = remember { mutableStateOf<GameFamily?>(null) }

    PartyTheme(reducedMotion = platform.systemReducedMotion || controller.reducedMotion) {
        CompositionLocalProvider(LocalDensity provides scaled) {
            BoxWithConstraints(Modifier.fillMaxSize().background(Palette.bg)) {
                if (!screenOnly && maxWidth >= WIDE_FROM) {
                    val columns = if (maxWidth >= FOUR_FROM) 4 else 3
                    val width = widthOf(controller.screen)
                    Row(Modifier.fillMaxSize()) {
                        // Not during the first start: it would be a way around the questions there.
                        // A game has the whole window to itself.
                        if (controller.onboarded && controller.screen != Screen.PLAYING) Sidebar(controller, shelf)
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            CompositionLocalProvider(
                                LocalContentWidth provides width,
                                LocalRoomy provides true,
                                LocalShelf provides Shelf(shelf.value, columns),
                            ) {
                                PartyApp(controller, platform)
                            }
                        }
                    }
                } else {
                    // The page keeps to the middle by itself; the picture behind it fills the window.
                    CompositionLocalProvider(LocalRoomy provides (maxWidth > PHONE_WIDTH)) {
                        PartyApp(controller, platform)
                    }
                }
            }
        }
    }
}
