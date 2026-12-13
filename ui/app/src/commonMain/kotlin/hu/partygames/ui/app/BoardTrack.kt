package hu.partygames.ui.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hu.partygames.games.online.table.Square

/** The squares from start to finish with the pawns on them; a TV gets bigger ones. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BoardTrack(squares: List<Square>, bigScreen: Boolean) {
    if (squares.isEmpty()) return
    val width = if (bigScreen) 62.dp else 46.dp
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        squares.forEach { square ->
            val here = square.pawns.isNotEmpty()
            Surface(
                modifier = Modifier.width(width),
                shape = RoundedCornerShape(8.dp),
                color = with(MaterialTheme.colorScheme) { if (here) primaryContainer else surfaceVariant },
                border = if (square.current) BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null,
            ) {
                Column(Modifier.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(square.icon)
                    Text(square.pawns.ifEmpty { " " }, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
    }
}
