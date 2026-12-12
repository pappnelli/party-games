package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import hu.partygames.ui.designsystem.PartyTheme

/** Readable from across the room. */
private const val TV_SCALE = 1.5f

/** What a browser shows: joining a room and playing in it. Nothing else of the app. */
@Composable
fun BrowserApp(controller: AppController, platform: PartyPlatform) {
    val density = LocalDensity.current
    val screenOnly = controller.online.screenOnly
    val scaled = if (screenOnly) Density(density.density * TV_SCALE, density.fontScale) else density

    PartyTheme {
        CompositionLocalProvider(LocalDensity provides scaled, LocalPlatform provides platform) {
            Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(Modifier.widthIn(max = if (screenOnly) 900.dp else 600.dp).fillMaxWidth().fillMaxHeight()) {
                    OnlineScreen(controller)
                }
            }
        }
    }
}
