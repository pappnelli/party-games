package hu.partygames.ui.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.unit.sp

private const val FLOAT_MILLIS = 3400
private const val SPIN_MILLIS = 6000
private const val PULSE_MILLIS = 1000
private const val SPARK_MILLIS = 600

/**
 * The big card of a question or a dare, in the family's colour with dark text.
 *
 * @param other the same text in the group's other languages.
 */
@Composable
fun BigCard(
    text: String,
    accent: Accent = Accents.pink,
    other: String? = null,
    kicker: String? = null,
    corner: String? = null,
) {
    val type = LocalPartyType.current
    val shape = Radii.large
    val float = rememberLoop(FLOAT_MILLIS, back = true)
    Column(
        Modifier.fillMaxWidth().graphicsLayer { translationY = -3.dp.toPx() * float.value }
            .glow(accent.glow, shape).background(accent.brush, shape).jelly(CARD_CORNER).clip(shape)
            .padding(start = 22.dp, end = 22.dp, top = 26.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        if (kicker != null || corner != null) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val style = type.label.copy(fontSize = 11.sp, color = Palette.ink.copy(alpha = 0.8f))
                Text(kicker.orEmpty().uppercase(), style = style)
                Text(corner.orEmpty().uppercase(), style = style)
            }
        }
        val main = type.titleL.copy(fontSize = 30.sp, lineHeight = 34.sp, color = Palette.ink)
        WholeWords(text, main, Modifier.fillMaxWidth(), TextAlign.Start)
        other?.let { Text(it, style = type.subtitle.copy(fontSize = 21.sp), color = Palette.ink) }
    }
}

/** The rule card in force, on top of every game; a tap swaps it. */
@Composable
fun ChaosBar(label: String, text: String, onClick: () -> Unit) {
    val type = LocalPartyType.current
    val shape = Radii.field
    val spin = rememberLoop(SPIN_MILLIS)
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth().pressable(source).glow(Palette.yellow, shape, Glow.HINT)
            .background(Palette.panelBottom, shape).background(Palette.yellow.copy(alpha = 0.08f), shape)
            .border(1.dp, Palette.yellow.copy(alpha = 0.55f), shape).clip(shape)
            .clickable(source, indication = FocusRing, role = Role.Button, onClick = onClick)
            .heightIn(min = Heights.touch).padding(horizontal = 14.dp, vertical = Spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PartyIcon("spiral", Modifier.graphicsLayer { rotationZ = spin.value * FULL_TURN }, IconGrad.YELLOW, 26.dp)
        Column {
            Text(label.uppercase(), style = type.label.copy(fontSize = 11.sp), color = Palette.yellow)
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
        Modifier.fillMaxWidth().background(Palette.shine.copy(alpha = 0.04f), shape)
            .border(1.dp, Palette.line, shape).padding(horizontal = 14.dp, vertical = Spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PartyIcon(icon, grad = grad, size = 20.dp)
        Text(text, Modifier.weight(1f), style = type.bodyM, color = Palette.tx)
        trailing?.let { Text(it, style = type.label.copy(fontSize = 11.sp), color = Palette.yellow) }
    }
}

/**
 * The countdown ring. The last ten seconds pulse in pink.
 *
 * @param left share of the time still left, from 1 down to 0.
 */
@Composable
fun CountdownRing(
    shown: String,
    left: Float,
    urgent: Boolean = false,
    accent: Accent = Accents.yellow,
    caption: String? = null,
) {
    val colors = if (urgent) Accents.pink else accent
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
            val width = 17.dp.toPx()
            val arc = Size(size.width - width, size.height - width)
            val corner = Offset(width / 2, width / 2)
            val halo = listOf(colors.to.copy(alpha = 0.3f), Color.Transparent)
            drawCircle(Brush.radialGradient(halo, center, size.width * HALO_REACH), size.width * HALO_REACH)
            drawCircle(Palette.bg, size.width / 2 - width / 2)
            drawArc(Palette.surf3, 0f, FULL_TURN, false, corner, arc, style = Stroke(width))
            rotate(-QUARTER_TURN) {
                val sweep = Brush.sweepGradient(listOf(colors.from, colors.to, colors.from))
                drawArc(sweep, 0f, FULL_TURN * left.coerceIn(0f, 1f), false, corner, arc, style = Stroke(width))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val type = LocalPartyType.current
            Text(shown, style = type.numberXl.copy(fontSize = if (small) 44.sp else 68.sp, brush = colors.brush))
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
            Modifier.size(132.dp).glow(accent.glow, CircleShape)
                .background(Palette.bg, CircleShape).background(accent.glow.copy(alpha = 0.18f), CircleShape)
                .border(2.dp, accent.glow, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(150.dp)) {
                rotate(spin.value * FULL_TURN) {
                    drawArc(accent.brush, 0f, QUARTER_TURN, false, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                }
            }
            PartyIcon(icon, grad = gradOf(accent), size = 72.dp, glow = true)
        }
        Text(kicker.uppercase(), style = type.label.copy(fontSize = 11.sp), color = accent.glow)
        WholeWords(title, type.displayM.copy(fontSize = 34.sp, lineHeight = 38.sp, color = Palette.tx))
    }
}

private const val FULL_TURN = 360f
private const val QUARTER_TURN = 90f
private const val PULSE = 0.04f
private const val SPARK_SHRINK = 0.4f
private const val HALO_REACH = 0.68f
private const val CARD_CORNER = 28
private val RING = 220.dp
private val SMALL_RING = 148.dp

/** Set where the screen is low, such as a phone held sideways. */
val LocalSmallRing = staticCompositionLocalOf { false }
