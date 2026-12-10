package hu.partygames.app

import android.app.Application
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.AndroidViewModel
import hu.partygames.core.content.Decks
import hu.partygames.core.model.Language
import hu.partygames.ui.app.AppController
import hu.partygames.ui.app.PartyApp
import hu.partygames.ui.app.Screen
import java.util.Locale

class PartyViewModel(application: Application) : AndroidViewModel(application) {
    val controller = AppController(
        deviceLanguage = if (Locale.getDefault().language == "hu") Language.HU else Language.EN,
        neverHaveIEverDeck = Decks.parse(
            application.assets.open("decks/never-have-i-ever.json").bufferedReader().use { it.readText() },
        ),
    )
}

class MainActivity : ComponentActivity() {
    private val viewModel: PartyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        // Nobody wants the screen to fall asleep mid-party.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            val controller = viewModel.controller
            BackHandler(enabled = controller.screen != Screen.HOME) { controller.back() }
            PartyApp(controller)
        }
    }
}
