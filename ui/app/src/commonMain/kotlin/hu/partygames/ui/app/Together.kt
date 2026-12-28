package hu.partygames.ui.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.SecondaryButton
import kotlinx.coroutines.delay

private const val FROM = 3
private const val BEAT = 800L

/** "3, 2, 1, now!" for the moments when everybody has to act at once. */
@Composable
internal fun TogetherCount(language: Language) {
    // Zero is "now"; null is before the first tap.
    var left by remember { mutableStateOf<Int?>(null) }
    var run by remember { mutableStateOf(0) }
    val platform = LocalPlatform.current
    LaunchedEffect(run) {
        if (run == 0) return@LaunchedEffect
        for (number in FROM downTo 1) {
            left = number
            platform.tick()
            delay(BEAT)
        }
        left = 0
        platform.alarm()
    }
    val start = LocalizedText("3-2-1, egyszerre!", "3-2-1, all together!")[language]
    // One height throughout, so that nothing below jumps while it counts.
    Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) {
        val number = left
        if (number == null) {
            SecondaryButton(start) { run++ }
        } else {
            val shown = if (number == 0) LocalizedText("MOST!", "NOW!")[language] else "$number"
            SecondaryButton(shown) { run++ }
        }
    }
}
