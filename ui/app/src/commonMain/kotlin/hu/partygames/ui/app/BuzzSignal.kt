package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import hu.partygames.core.model.Language
import hu.partygames.games.online.table.TableView
import hu.partygames.games.online.table.Task
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.Radii
import hu.partygames.ui.designsystem.Spacing
import kotlinx.coroutines.delay

private const val FRAME = 16L

/**
 * The pictured round on several phones: the pictures come by the server's clock, and the one that fits
 * the task at [Task.Buzz.goAt]. Nothing changes colour, the picture itself is the signal.
 */
@Composable
internal fun SignalBuzzer(task: Task.Buzz, key: Any, language: Language, now: () -> Long, onPress: () -> Unit) {
    var shown by remember(key) { mutableStateOf(-1) }
    LaunchedEffect(key) {
        val last = task.pictures.lastIndex
        val beat = task.beat.coerceAtLeast(1)
        while (shown < last) {
            shown = (task.fits + (now() - task.goAt).floorDiv(beat)).coerceAtMost(last.toLong()).toInt()
            delay(FRAME)
        }
    }
    Column(
        Modifier.fillMaxWidth().height(260.dp).background(Palette.surf, Radii.large)
            .border(2.dp, Palette.violet, Radii.large)
            .clickable(role = Role.Button, onClick = onPress)
            .padding(Spacing.medium),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterVertically),
    ) {
        val style = LocalPartyType.current.titleM.copy(textAlign = TextAlign.Center)
        task.ask?.let { Text(it[language], style = style, color = Palette.yellow) }
        task.pictures.getOrNull(shown)?.let { Picture(it, language) }
    }
}

/** A pictured round says what to do itself; anything above it would push the picture off the screen. */
internal fun TableView.bare(): TableView =
    if ((task as? Task.Buzz)?.pictures.isNullOrEmpty()) this else copy(title = null, info = null)
