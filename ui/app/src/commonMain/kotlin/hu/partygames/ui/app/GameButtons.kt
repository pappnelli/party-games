package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import hu.partygames.ui.designsystem.FixedLetters
import hu.partygames.ui.designsystem.Spacing

/** The buttons under an online game share a row where they fit, leaving the height to the game. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GameButtons(content: @Composable () -> Unit) {
    // With the largest system letters three buttons would take two rows from the game.
    FixedLetters(most = 1f) {
        FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Arrangement.spacedBy(Spacing.tiny)) { content() }
    }
}
