package hu.partygames.ui.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private const val SPIN_MILLIS = 6000
private const val PULSE_MILLIS = 1000
private const val SPARK_MILLIS = 600

/**
 * The question or the dare itself: large words straight on the picture.
 *
 * @param other the same text in the group's other languages.
 * @param kicker what to do with it, above.
 * @param corner a few words at the right of that.
 */
@Composable
fun BigCard(
    text: String,
    other: String? = null,
    kicker: String? = null,
    corner: String? = null,
    /** Links about the card itself, on a line of their own under it. */
    tools: (@Composable () -> Unit)? = null,
) {
    val type = LocalPartyType.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (kicker != null || corner != null) {
            // With large letters the corner goes under the kicker instead of squeezing it.
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    kicker.orEmpty().replaceFirstChar { it.uppercase() },
                    style = type.bodyL.copy(fontSize = 18.sp),
                    color = Palette.tx,
                )
                corner?.let { Text(it, style = type.bodyM, color = Palette.tx2) }
            }
        }
        val size = when {
            text.length < SHORT_CARD -> 38
            text.length < LONG_CARD -> 32
            else -> 27
        }
        val main = type.titleL.copy(
            fontSize = size.sp,
            lineHeight = (size * CARD_LINE).sp,
            letterSpacing = (-0.02f).em,
            color = Palette.tx,
        )
        WholeWords(text, main.lit(Palette.shadow), Modifier.fillMaxWidth(), TextAlign.Start)
        other?.let { Text(it, style = type.bodyL, color = Palette.tx2) }
        tools?.let {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { it() }
        }
    }
}

private const val SHORT_CARD = 40
private const val LONG_CARD = 110
private const val CARD_LINE = 1.17f

/** The rule card in force, on top of every game; a tap swaps it. */
@Composable
fun ChaosBar(label: String, text: String, onClick: () -> Unit) {
    val type = LocalPartyType.current
    val shape = Radii.field
    val spin = rememberLoop(SPIN_MILLIS)
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth().pressable(source).glass(shape, Palette.gold).clip(shape)
            .clickable(source, indication = FocusRing, role = Role.Button, onClick = onClick)
            .heightIn(min = Heights.touch).padding(horizontal = 14.dp, vertical = Spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PartyIcon("spiral", Modifier.graphicsLayer { rotationZ = spin.value * FULL_TURN }, IconGrad.YELLOW, 26.dp)
        Column {
            Text(label, style = type.label, color = Palette.tx2)
            Text(text, style = type.bodyM.copy(fontWeight = type.button.fontWeight), color = Palette.tx)
        }
    }
}

/** A quiet row with an icon: a rule in force, a reminder to drink water. */
@Composable
fun NoteRow(text: String, icon: String = "push-pin", grad: IconGrad = IconGrad.ORANGE, trailing: String? = null) {
    val type = LocalPartyType.current
    val shape = Radii.field
    Row(
        Modifier.fillMaxWidth().glass(shape).padding(horizontal = 14.dp, vertical = Spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PartyIcon(icon, grad = grad, size = 20.dp)
        Text(text, Modifier.weight(1f), style = type.bodyM, color = Palette.tx)
        trailing?.let { Text(it, style = type.label, color = Palette.tx2) }
    }
}

/**
 * The countdown ring: a neon tube that burns down. In the last ten seconds it pulses in red.
 *
 * @param left share of the time still left, from 1 down to 0.
 */
@Composable
fun CountdownRing(shown: String, left: Float, urgent: Boolean = false, caption: String? = null) {
    val light = if (urgent) Palette.coral else sceneAccent.glow
    val pulse = rememberLoop(PULSE_MILLIS, back = true)
    Box(
        Modifier.fillMaxWidth().graphicsLayer {
            val grow = if (urgent) 1f + PULSE * pulse.value else 1f
            scaleX = grow
            scaleY = grow
        },
        contentAlignment = Alignment.Center,
    ) {
        val small = LocalSmallRing.current
        Canvas(Modifier.size(if (small) SMALL_RING else RING)) {
            val width = 5.dp.toPx()
            val inset = 12.dp.toPx()
            val arc = Size(size.width - 2 * inset, size.height - 2 * inset)
            val corner = Offset(inset, inset)
            drawCircle(Palette.bg.copy(alpha = 0.45f), arc.width / 2)
            drawCircle(Palette.line, arc.width / 2, style = Stroke(width))
            rotate(-QUARTER_TURN) {
                val sweep = FULL_TURN * left.coerceIn(0f, 1f)
                RING_LIGHT.forEach { (thick, alpha) ->
                    val tube = Stroke(thick.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(light.copy(alpha = alpha), 0f, sweep, false, corner, arc, style = tube)
                }
                drawArc(Palette.shine, 0f, sweep, false, corner, arc, style = Stroke(width, cap = StrokeCap.Round))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val type = LocalPartyType.current
            Text(shown, style = type.numberXl.copy(fontSize = if (small) 42.sp else 62.sp), color = Palette.tx)
            caption?.let { Text(it.uppercase(), style = type.label.copy(fontSize = 11.sp), color = Palette.tx3) }
        }
    }
}

/** A burning fuse with a spark at its end. */
@Composable
fun Fuse(left: Float) {
    val spark = rememberLoop(SPARK_MILLIS, back = true)
    Canvas(Modifier.fillMaxWidth().height(28.dp)) {
        val high = 14.dp.toPx()
        val top = (size.height - high) / 2
        val round = CornerRadius(high / 2)
        drawRoundRect(Palette.surf3, Offset(0f, top), Size(size.width, high), round)
        val burnt = size.width * left.coerceIn(0f, 1f)
        drawRoundRect(Accents.orange.brush, Offset(0f, top), Size(burnt, high), round)
        val at = Offset(burnt, size.height / 2)
        val reach = 16.dp.toPx() * (1f - SPARK_SHRINK * spark.value)
        val fire = listOf(Palette.shine, Palette.yellow, Palette.amber, Color.Transparent)
        drawCircle(Brush.radialGradient(fire, at, reach), reach, at)
    }
}

/** The orb that reveals a secret role. */
@Composable
fun RoleReveal(icon: String, kicker: String, title: String, accent: Accent = Accents.violet) {
    val type = LocalPartyType.current
    val spin = rememberLoop(SPIN_MILLIS)
    Column(
        Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        Box(
            Modifier.size(132.dp).glow(accent.glow, CircleShape, Glow.HINT).glass(CircleShape, accent.glow),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(150.dp)) {
                rotate(spin.value * FULL_TURN) {
                    drawArc(accent.brush, 0f, QUARTER_TURN, false, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                }
            }
            PartyIcon(icon, grad = gradOf(accent), size = 72.dp, glow = true)
        }
        Text(kicker, style = type.label, color = Palette.tx2)
        WholeWords(title, type.displayL.copy(fontSize = 48.sp, lineHeight = 52.sp, color = Palette.tx).lit(accent.glow))
    }
}

private const val FULL_TURN = 360f
private const val QUARTER_TURN = 90f
private const val PULSE = 0.04f
private const val SPARK_SHRINK = 0.4f
private val RING_LIGHT = listOf(20 to 0.14f, 14 to 0.24f, 9 to 0.45f)
private val RING = 220.dp
private val SMALL_RING = 148.dp

/** Set where the screen is low, such as a phone held sideways. */
val LocalSmallRing = staticCompositionLocalOf { false }
