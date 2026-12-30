package hu.partygames.ui.app

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import hu.partygames.ui.designsystem.LocalScene
import hu.partygames.ui.designsystem.PartyTheme
import hu.partygames.ui.designsystem.Performance
import kotlinx.coroutines.delay

private const val CHAOS_MINUTES = 10
private const val BIG_TEXT = 1.15f

/** The same device with its ticking and alarm switched off. */
private class Silent(device: PartyPlatform) : PartyPlatform by device {
    override fun tick() = Unit
    override fun alarm() = Unit
    override fun cue(cue: Cue) = Unit
}

@Composable
fun PartyApp(controller: AppController, platform: PartyPlatform = object : PartyPlatform {}) {
    val chaos = controller.chaos
    val card = chaos.current?.takeIf { chaos.on }?.let { ChaosCard(it) { chaos.next() } }
    if (chaos.on && chaos.current != null) {
        LaunchedEffect(chaos.current) {
            delay(CHAOS_MINUTES * 60_000L)
            chaos.next()
        }
    }

    val still = platform.systemReducedMotion || controller.reducedMotion
    SideEffect { Performance.lowPower = controller.lowPower }
    val density = LocalDensity.current
    val letters = if (controller.bigText) Density(density.density, density.fontScale * BIG_TEXT) else density
    val device = remember(platform, controller.sound) { if (controller.sound) platform else Silent(platform) }

    PartyTheme(reducedMotion = still) {
        CompositionLocalProvider(
            LocalDensity provides letters,
            LocalWaterReminder provides controller.waterReminder,
            LocalPlatform provides device,
            LocalBilingual provides controller.bilingual,
            LocalChaos provides card,
            LocalSideGame provides controller::startSide,
            LocalBadCards provides controller.badCards,
            LocalUndo provides controller.undo,
            LocalScene provides controller.tour.sceneOf(controller.screen, controller.setUp),
        ) {
            RoomKeeper(controller, platform.server)
            // Remembers each screen's scroll position, so "back" returns to where you were in the list.
            val screens = rememberSaveableStateHolder()
            Box {
                screens.SaveableStateProvider(controller.screen.name) {
                    when (controller.screen) {
                        Screen.HOME -> HomeScreen(controller)
                        Screen.PARTY -> PartySetupScreen(controller)
                        Screen.GAME_SETUP -> GameSetupScreen(controller)
                        Screen.ROOM_GAME -> RoomGameScreen(controller)
                        Screen.PLAYING -> Playing(controller)
                        Screen.RESULTS -> ResultsScreen(controller)
                        Screen.AWARDS -> AwardsScreen(controller)
                        Screen.NEXT -> NextGameScreen(controller)
                        Screen.ABOUT -> AboutScreen(controller)
                        Screen.PAST -> PastScreen(controller)
                        Screen.CHAOS -> ChaosScreen(controller)
                        Screen.MIX -> MixScreen(controller)
                        Screen.ONLINE -> OnlineScreen(controller)
                        Screen.DECKS -> OwnDecksScreen(controller)
                        Screen.SETTINGS -> SettingsScreen(controller)
                        Screen.HELP -> HelpScreen(controller)
                        Screen.LANGUAGE -> LanguageScreen(controller)
                        Screen.WELCOME -> WelcomeScreen(controller)
                    }
                }
                if (platform.opening) OpeningScreen(controller, controller.tour.city)
                UndoBar(controller.undo, controller.language, Modifier.align(Alignment.TopCenter))
            }
        }
    }
}

@Composable
private fun Playing(controller: AppController) {
    val side = controller.side
    val running = side ?: controller.running ?: return
    // A new game must not inherit timers or typed text from the previous one.
    key(running) {
        val id = if (side != null) controller.sideId else controller.game.id
        val twists = rememberTwists(controller, id)
        val game = controller.games.firstOrNull { it.id == id }
        CompositionLocalProvider(
            LocalTwists provides twists,
            LocalGame provides game,
            LocalLeave provides controller.leave,
            LocalScene provides playScene(id),
        ) {
            running.Content(controller.language) {
                if (side != null) controller.finishSide() else controller.finishGame()
            }
        }
    }
}
