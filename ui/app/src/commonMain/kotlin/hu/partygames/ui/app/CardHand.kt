package hu.partygames.ui.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import hu.partygames.core.model.Language
import hu.partygames.games.online.table.Face
import hu.partygames.ui.designsystem.FixedLetters

private val Tints =
    listOf(Color(0xFF1B1B1F), Color(0xFFC62828), Color(0xFF9A6700), Color(0xFF2E7D32), Color(0xFF1565C0))
private const val IDLE = 0.55f
private const val STACKED = 3
private const val CARD_WIDTH = 60
private const val CARD_HEIGHT = 86
private const val LIFT = 4
private const val EDGE = 0.2f
private const val DEAL_MILLIS = 350
private const val THROW_MILLIS = 450
private const val THROW_HEIGHTS = 3f
private const val THROW_TURN = 200f
private const val QUARTER_TURN = 90f
private const val HALF_TURN = 180f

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
 * the others are faded. A card that was not there before is dealt in; with [thrown] it flies onto the table.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CardRow(
    faces: List<Face>,
    language: Language,
    thrown: Boolean = false,
    onPlay: ((String) -> Unit)? = null,
) {
    if (faces.isEmpty()) return
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val seen = mutableMapOf<String, Int>()
        faces.forEach { face ->
            // Keyed by the card and not by its place, so that playing one does not deal the others again.
            val copy = seen.getOrElse(face.label.en) { 0 }
            seen[face.label.en] = copy + 1
            key(face.label.en, copy) {
                val move = face.move?.takeIf { onPlay != null }
                val bright = onPlay == null || move != null || faces.none { it.move != null }
                Card(face, language, bright, thrown, move?.let { { onPlay?.invoke(it) } })
            }
        }
    }
}

@Composable
private fun Card(face: Face, language: Language, bright: Boolean, thrown: Boolean, onClick: (() -> Unit)?) {
    val dealt = remember { Animatable(0f) }
    LaunchedEffect(Unit) { dealt.animateTo(1f, tween(if (thrown) THROW_MILLIS else DEAL_MILLIS)) }
    val playable = onClick != null
    val lift by animateDpAsState(if (playable) (-LIFT).dp else 0.dp)
    Surface(
        modifier = Modifier
            .offset(y = lift)
            .graphicsLayer {
                val left = 1f - dealt.value
                if (thrown) {
                    translationY = left * size.height * THROW_HEIGHTS
                    rotationZ = left * THROW_TURN
                    scaleX = 1f + left / 2
                    scaleY = 1f + left / 2
                } else {
                    translationY = left * size.height / 2
                    rotationY = left * QUARTER_TURN
                    alpha = dealt.value
                }
            }
            .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)),
        shape = RoundedCornerShape(10.dp),
        color = Color.White.copy(alpha = if (bright) 1f else IDLE),
        border = if (playable) {
            BorderStroke(3.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, Color.Black.copy(alpha = EDGE))
        },
        shadowElevation = if (playable) 6.dp else 1.dp,
    ) {
        val rank = face.rank
        val pip = face.pip
        if (rank != null && pip != null) {
            FixedLetters { SuitCard(rank[language], pip, Tints[face.tint], face.court) }
        } else {
            NamedCard(face.label[language], Tints[face.tint])
        }
    }
}

/** A card with a rank and a suit: the rank in two corners, the suit large in the middle. */
@Composable
private fun SuitCard(rank: String, pip: String, ink: Color, court: Int?) {
    Box(Modifier.size(CARD_WIDTH.dp, CARD_HEIGHT.dp).padding(4.dp)) {
        Text(rank, Modifier.align(Alignment.TopStart), color = ink, style = MaterialTheme.typography.labelLarge)
        if (court == null) {
            Text(pip, Modifier.align(Alignment.Center), color = ink, style = MaterialTheme.typography.headlineMedium)
        } else {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                CourtFigure(court, ink)
                Text(pip, color = ink, style = MaterialTheme.typography.titleMedium)
            }
        }
        Text(
            rank,
            Modifier.align(Alignment.BottomEnd).rotate(HALF_TURN),
            color = ink,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

/** A card that is only known by its name. */
@Composable
private fun NamedCard(name: String, ink: Color) {
    Box(
        Modifier.widthIn(min = CARD_WIDTH.dp).heightIn(min = CARD_HEIGHT.dp).padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(name, color = ink, style = MaterialTheme.typography.titleMedium)
    }
}
