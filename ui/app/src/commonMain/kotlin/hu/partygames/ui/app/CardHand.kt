package hu.partygames.ui.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import hu.partygames.core.model.Language
import hu.partygames.games.online.table.Face

private val Tints =
    listOf(Color(0xFF1B1B1F), Color(0xFFC62828), Color(0xFF9A6700), Color(0xFF2E7D32), Color(0xFF1565C0))
private const val IDLE = 0.55f
private const val STACKED = 3

/** Up to three buttons under each other, more side by side so that they do not push the game off the screen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlayButtons(labels: List<String>, onPress: (Int) -> Unit) {
    if (labels.size <= STACKED) {
        labels.forEachIndexed { index, label -> SecondaryButton(label) { onPress(index) } }
    } else {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            labels.forEachIndexed { index, label -> OutlinedButton({ onPress(index) }) { Text(label) } }
        }
    }
}

/**
 * Cards side by side. With [onPlay] they are a hand: those that can be played are bright and can be tapped,
 * the others are faded.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CardRow(faces: List<Face>, language: Language, onPlay: ((String) -> Unit)? = null) {
    if (faces.isEmpty()) return
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        faces.forEach { face ->
            val move = face.move?.takeIf { onPlay != null }
            val bright = onPlay == null || move != null || faces.none { it.move != null }
            Surface(
                modifier = if (move == null) Modifier else Modifier.clickable { onPlay?.invoke(move) },
                shape = RoundedCornerShape(10.dp),
                color = Color.White.copy(alpha = if (bright) 1f else IDLE),
                border = move?.let { BorderStroke(3.dp, MaterialTheme.colorScheme.primary) },
            ) {
                Text(
                    face.label[language],
                    Modifier.padding(horizontal = 14.dp, vertical = 18.dp),
                    color = Tints[face.tint],
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
        }
    }
}
