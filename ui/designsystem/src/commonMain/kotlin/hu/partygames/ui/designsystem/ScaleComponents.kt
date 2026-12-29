package hu.partygames.ui.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val TRACK_HEIGHT = 130.dp
private val TAG_WIDTH = 96.dp
private const val FULL = 100
private const val DIMMED = 0.3f
private const val FAINTEST = 0.35f
private const val STEP = 0.3f
private val Marks = listOf(0, 25, 50, 75, FULL)

/**
 * A scale from 0 to 100 between two extremes, with the scoring zones and the guess.
 *
 * @param target where the aim is; null while it must stay hidden.
 * @param guess the marker, with [tag] above it; null before there is one.
 */
@Composable
fun ScaleDial(guess: Int?, target: Int?, zones: List<Int>, tag: String = "", onTurn: ((Int) -> Unit)? = null) {
    val turn by rememberUpdatedState(onTurn)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(TRACK_HEIGHT + 36.dp)) {
            val width = maxWidth
            Canvas(
                Modifier.fillMaxWidth().height(TRACK_HEIGHT).align(Alignment.BottomStart)
                    .pointerInput(Unit) {
                        detectTapGestures { turn?.invoke((it.x * FULL / size.width).toInt()) }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            turn?.invoke((change.position.x * FULL / size.width).toInt())
                        }
                    },
            ) {
                val unit = size.width / FULL
                val corner = CornerRadius(20.dp.toPx())
                val colors = listOf(Palette.teal, Palette.blue, Palette.violet, Palette.pink)
                // The track steps back when the target is shown, so the zones stand out.
                val strength = if (target == null) 1f else DIMMED
                drawRoundRect(Brush.horizontalGradient(colors), cornerRadius = corner, alpha = strength)
                if (target != null) {
                    // Wider zones first, so the best one is drawn on top.
                    zones.reversed().forEachIndexed { index, distance ->
                        val from = (target - distance).coerceAtLeast(0)
                        val to = (target + distance).coerceAtMost(FULL)
                        drawRect(
                            Palette.yellow.copy(alpha = FAINTEST + STEP * index),
                            Offset(from * unit, 0f),
                            Size((to - from) * unit, size.height),
                        )
                    }
                }
                if (guess != null) {
                    val x = guess * unit
                    drawLine(Palette.ink, Offset(x, -8.dp.toPx()), Offset(x, size.height + 8.dp.toPx()), 9.dp.toPx())
                    drawLine(Palette.shine, Offset(x, -6.dp.toPx()), Offset(x, size.height + 6.dp.toPx()), 4.dp.toPx())
                }
            }
            if (guess != null && tag.isNotEmpty()) {
                val at = width * (guess / FULL.toFloat()) - TAG_WIDTH / 2
                Column(
                    Modifier.offset(x = at.coerceIn(0.dp, width - TAG_WIDTH)).width(TAG_WIDTH),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        tag,
                        Modifier.background(Palette.surf2, Radii.pill).border(2.dp, Palette.shine, Radii.pill)
                            .padding(horizontal = Spacing.medium, vertical = 2.dp),
                        style = LocalPartyType.current.button,
                        color = Palette.tx,
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Marks.forEach { Caption("$it") }
        }
    }
}

/** One of several statements, numbered; [mark] names what gives it away once that is known. */
@Composable
fun AnswerLine(number: Int, text: String, mark: String? = null) {
    val type = LocalPartyType.current
    val lit = mark != null
    val light = if (lit) Modifier.glow(Palette.pink, Radii.medium, Glow.HINT) else Modifier
    Row(
        Modifier.fillMaxWidth().then(light)
            .background(if (lit) Palette.pink.copy(alpha = 0.1f) else Palette.shine.copy(alpha = 0.04f), Radii.medium)
            .border(1.dp, if (lit) Palette.pink else Palette.line, Radii.medium)
            .heightIn(min = Heights.touch).padding(horizontal = Spacing.large, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val color = if (lit) Palette.pink else Palette.teal
        Column(
            Modifier.size(30.dp).background(color.copy(alpha = 0.16f), CircleShape),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) { Text("$number", style = type.label, color = color) }
        Text(text, Modifier.weight(1f), style = type.bodyL.copy(fontWeight = FontWeight.SemiBold), color = Palette.tx)
        mark?.let { Text(it, style = type.label, color = Palette.pink) }
    }
}

/** How many chose one side: the frame fills as far as its [share] of the votes. */
@Composable
fun ResultBar(
    kicker: String,
    text: String,
    count: Int,
    share: Float,
    accent: Accent,
    voters: @Composable ColumnScope.() -> Unit,
) {
    val type = LocalPartyType.current
    Column(
        Modifier.fillMaxWidth().glass(Radii.large).clip(Radii.large)
            .drawBehind { drawRect(accent.glow.copy(alpha = 0.16f), size = size.copy(width = size.width * share)) }
            .padding(Spacing.large),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) {
            Column(Modifier.weight(1f)) {
                Caption(kicker)
                Text(text, style = type.bodyL.copy(fontWeight = FontWeight.SemiBold), color = Palette.tx)
            }
            Text("$count", style = type.displayM.copy(fontSize = 34.sp), color = accent.glow)
        }
        voters()
    }
}

/** Those who sit together for this round, on one line. */
@Composable
fun PairRow(names: List<String>) {
    // A name that does not fit beside the other goes to the next line whole.
    FlowRow(
        Modifier.fillMaxWidth().glass(Radii.field).padding(Spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterHorizontally),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        val style = LocalPartyType.current.bodyL.copy(fontWeight = FontWeight.SemiBold)
        names.forEachIndexed { index, name ->
            if (index > 0) PartyIcon("handshake", grad = IconGrad.VIOLET, size = 20.dp)
            Text(name, style = style, color = Palette.tx)
        }
    }
}
