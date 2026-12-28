package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.games.online.table.Task
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.Glow
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.Radii
import hu.partygames.ui.designsystem.glow
import kotlinx.coroutines.delay

private const val FRAME_MILLIS = 16L

/** Turns green when the game's clock reaches [goAt]; pressing earlier counts as a false start. */
@Composable
internal fun Buzzer(goAt: Long, key: Any, language: Language, now: () -> Long, onPress: () -> Unit) {
    var go by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key) {
        while (now() < goAt) delay(FRAME_MILLIS)
        go = true
    }
    val label = if (go) LocalizedText("MOST!", "NOW!") else LocalizedText("Várj…", "Wait…")
    val shape = Radii.large
    val look = if (go) {
        Modifier.glow(Palette.green, shape, Glow.SPOTLIGHT).background(Accents.green.brush, shape)
    } else {
        Modifier.background(Palette.surf, shape).border(2.dp, Palette.violet, shape)
    }
    Box(
        Modifier.fillMaxWidth().height(260.dp).then(look).clickable(role = Role.Button, onClick = onPress),
        contentAlignment = Alignment.Center,
    ) {
        Text(label[language], style = LocalPartyType.current.displayL, color = if (go) Palette.ink else Palette.tx)
    }
}
