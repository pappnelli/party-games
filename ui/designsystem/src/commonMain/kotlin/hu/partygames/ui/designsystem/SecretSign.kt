package hu.partygames.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** How many secrets lie open on the screen; the screen lights its edges while there are any. */
internal val LocalSecrets = compositionLocalOf<MutableIntState?> { null }

private const val PULSE_MILLIS = 1_100
private const val DIMMED = 0.5f
private const val WEAKEST = 0.55f

/**
 * A lit tape across the whole width that nobody can miss: what stands here is for one pair of eyes.
 *
 * @param open the secret itself is on the screen, so the edges of the screen glow too.
 */
@Composable
fun SecretSign(text: String, open: Boolean = true) {
    val secrets = LocalSecrets.current
    DisposableEffect(secrets, open) {
        if (open) secrets?.let { it.intValue++ }
        onDispose { if (open) secrets?.let { it.intValue-- } }
    }
    val tape = Brush.horizontalGradient(listOf(Palette.gold, Palette.yellow, Palette.gold))
    val reach = if (LocalRoomy.current) Modifier.clip(Radii.medium) else Modifier.edgeToEdge(Spacing.screen)
    Row(
        reach.fillMaxWidth().background(tape)
            .heightIn(min = Heights.touch).padding(horizontal = Spacing.screen, vertical = Spacing.small),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PartyIcon("eye-slash", grad = IconGrad.INK, size = 30.dp)
        val style = LocalPartyType.current.titleM.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text(text, style = style, color = Palette.ink)
    }
}

/** Reaches over the margin of the page on both sides. */
private fun Modifier.edgeToEdge(margin: Dp) = layout { measurable, constraints ->
    val more = margin.roundToPx()
    val wide = constraints.maxWidth + 2 * more
    val placeable = measurable.measure(constraints.copy(minWidth = wide, maxWidth = wide))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-more, 0) }
}

/** Darkens the picture and lets the edges of the screen glow while a secret is open. */
@Composable
internal fun Modifier.secretEdges(open: Boolean): Modifier {
    if (!open) return this
    val pulse = rememberLoop(PULSE_MILLIS, back = true, still = 1f)
    return drawBehind {
        drawRect(Palette.bg.copy(alpha = DIMMED))
        val light = Palette.gold.copy(alpha = WEAKEST + (1 - WEAKEST) * pulse.value)
        val deep = 26.dp.toPx()
        val line = 4.dp.toPx()
        val fade = listOf(light.copy(alpha = light.alpha * DIMMED), Color.Transparent)
        val (w, h) = size
        drawRect(Brush.horizontalGradient(fade, 0f, deep), size = Size(deep, h))
        drawRect(Brush.horizontalGradient(fade.reversed(), w - deep, w), Offset(w - deep, 0f), Size(deep, h))
        drawRect(Brush.verticalGradient(fade, 0f, deep), size = Size(w, deep))
        drawRect(Brush.verticalGradient(fade.reversed(), h - deep, h), Offset(0f, h - deep), Size(w, deep))
        drawRect(light, size = Size(line, h))
        drawRect(light, Offset(w - line, 0f), Size(line, h))
    }
}
