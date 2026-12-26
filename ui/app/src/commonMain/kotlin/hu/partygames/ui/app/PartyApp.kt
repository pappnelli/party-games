package hu.partygames.ui.app

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import hu.partygames.ui.designsystem.PartyTheme
import kotlinx.coroutines.delay

private const val CHAOS_MINUTES = 10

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

    PartyTheme {
        CompositionLocalProvider(
            LocalPlatform provides platform,
            LocalBilingual provides controller.bilingual,
            LocalChaos provides card,
            LocalSideGame provides controller::startSide,
            LocalBadCards provides controller.badCards,
            LocalUndo provides controller.undo,
        ) {
            // Remembers each screen's scroll position, so "back" returns to where you were in the list.
            val screens = rememberSaveableStateHolder()
            Box {
                screens.SaveableStateProvider(controller.screen.name) {
                    when (controller.screen) {
                        Screen.HOME -> HomeScreen(controller)
                        Screen.PARTY -> PartySetupScreen(controller)
                        Screen.GAME_SETUP -> GameSetupScreen(controller)
                        Screen.PLAYING -> Playing(controller)
                        Screen.RESULTS -> ResultsScreen(controller)
                        Screen.AWARDS -> AwardsScreen(controller)
                        Screen.CHAOS -> ChaosScreen(controller)
                        Screen.MIX -> MixScreen(controller)
                        Screen.ONLINE -> OnlineScreen(controller)
                        Screen.DECKS -> OwnDecksScreen(controller)
                    }
                }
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
        running.Content(controller.language) {
            if (side != null) controller.finishSide() else controller.finishGame()
        }
    }
}
