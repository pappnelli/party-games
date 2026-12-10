package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import hu.partygames.ui.designsystem.PartyTheme

@Composable
fun PartyApp(controller: AppController, platform: PartyPlatform = object : PartyPlatform {}) {
    PartyTheme {
        CompositionLocalProvider(LocalPlatform provides platform) {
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
