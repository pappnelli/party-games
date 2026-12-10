package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import hu.partygames.ui.designsystem.PartyTheme

@Composable
fun PartyApp(controller: AppController, platform: PartyPlatform = object : PartyPlatform {}) {
    PartyTheme {
        CompositionLocalProvider(LocalPlatform provides platform) {
            // Remembers each screen's scroll position, so "back" returns to where you were in the list.
            val screens = rememberSaveableStateHolder()
            screens.SaveableStateProvider(controller.screen.name) {
                when (controller.screen) {
                    Screen.HOME -> HomeScreen(controller)

                    Screen.PARTY -> PartySetupScreen(controller)

                    Screen.GAME_SETUP -> GameSetupScreen(controller)

                    Screen.PLAYING -> controller.running?.let { running ->
                        // A new game must not inherit timers or typed text from the previous one.
                        key(running) { running.Content(controller.language) { controller.goTo(Screen.RESULTS) } }
                    }

                    Screen.RESULTS -> ResultsScreen(controller)
                }
            }
        }
    }
}
