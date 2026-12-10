package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import hu.partygames.ui.designsystem.PartyTheme

@Composable
fun PartyApp(controller: AppController) {
    PartyTheme {
        when (controller.screen) {
            Screen.HOME -> HomeScreen(controller)
            Screen.PARTY -> PartySetupScreen(controller)
            Screen.GAME_SETUP -> GameSetupScreen(controller)
            Screen.PLAYING -> NhieScreen(controller)
            Screen.RESULTS -> ResultsScreen(controller)
        }
    }
}
