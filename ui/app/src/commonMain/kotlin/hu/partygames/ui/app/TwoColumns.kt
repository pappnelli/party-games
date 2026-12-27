package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import hu.partygames.ui.designsystem.Spacing

/** Side by side in a wide browser, one under the other on a phone. */
@Composable
internal fun TwoColumns(
    first: @Composable ColumnScope.() -> Unit,
    second: @Composable ColumnScope.() -> Unit,
    firstWeight: Float = 1f,
    /** On a phone the second may belong above the first, as a rule card does above the game. */
    secondOnTop: Boolean = false,
) {
    if (LocalShelf.current.columns > 1) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.large)) {
            Column(Modifier.weight(firstWeight), verticalArrangement = Arrangement.spacedBy(Spacing.medium)) { first() }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.medium)) { second() }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
            if (secondOnTop) second()
            first()
            if (!secondOnTop) second()
        }
    }
}
