package hu.partygames.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import hu.partygames.ui.app.PartyApp
import hu.partygames.ui.app.Screen

class MainActivity : ComponentActivity() {
    private val viewModel: PartyViewModel by viewModels()
    private lateinit var platform: AndroidPlatform

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        platform = AndroidPlatform(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        // Nobody wants the screen to fall asleep mid-party.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            val controller = viewModel.controller
            BackHandler(enabled = controller.screen != Screen.HOME) { controller.back() }
            PartyApp(controller, platform)
        }
    }

    override fun onDestroy() {
        platform.release()
        super.onDestroy()
    }
}
