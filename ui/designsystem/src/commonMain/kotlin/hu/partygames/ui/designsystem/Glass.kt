package hu.partygames.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

private val Pane = Brush.verticalGradient(listOf(Color(0x2BFFE8EE), Color(0x17FFE8EE)))
private val Edge = Brush.verticalGradient(listOf(Color(0x47FFF0EB), Color(0x0FFFF0EB)))
private val Smoke = Color(0x7A2A1029)

/** A pane of frosted glass: what every panel and round button is made of. [tint] colours it. */
fun Modifier.glass(shape: Shape, tint: Color = Color.Transparent): Modifier =
    background(Smoke, shape).background(Pane, shape).background(tint.copy(alpha = tint.alpha * TINT), shape)
        .border(1.dp, Edge, shape)

private const val TINT = 0.24f

/** What every quiet button is made of: glass, but with an edge that says it can be pressed. */
fun Modifier.ghost(shape: Shape, edge: Color = Palette.tx, tint: Color = Color.Transparent): Modifier =
    background(Smoke, shape).background(Pane, shape).background(tint.copy(alpha = tint.alpha * TINT), shape)
        .border(1.25.dp, edge.copy(alpha = GHOST_EDGE), shape)

private const val GHOST_EDGE = 0.55f

/** What is chosen is light, everywhere in the app; the words on it are [Palette.ink]. */
fun Modifier.chosen(shape: Shape): Modifier = background(Palette.shine, shape)

/** A slice of evening sky, which fills the main buttons. */
internal fun Modifier.sky(accent: Accent, shape: Shape): Modifier = background(accent.to, shape)
    .background(SpotLight(accent.from, x = 0.08f, y = -0.3f, reach = 0.8f), shape)
    .background(SpotLight(Color(0xFFFFE7A8), x = 0.82f, y = 1.3f, reach = 0.6f), shape)

/** The thin line under rows and words to choose from. */
fun Modifier.hairline(): Modifier = drawBehind {
    val y = size.height - 0.5.dp.toPx()
    drawLine(Palette.line2, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
}

/** The lit piece of a neon tube along the bottom: it marks what is chosen. */
internal fun Modifier.tube(color: Color): Modifier = drawBehind { tube(color, 0f, size.width, size.height) }

/** A lit tube from [from] to [to], its middle at the height [y]. */
internal fun DrawScope.tube(color: Color, from: Float, to: Float, y: Float) {
    val wide = to - from
    if (wide <= 0f) return
    val middle = Offset(from + wide / 2, y)
    if (!Performance.lowPower) {
        val reach = wide * HALO_WIDTH
        scale(1f, minOf(1f, 26.dp.toPx() / reach), middle) {
            val light = listOf(color.copy(alpha = 0.55f), color.copy(alpha = 0.16f), Color.Transparent)
            drawCircle(Brush.radialGradient(light, middle, reach), reach, middle)
        }
        HALOES.forEach { (grow, alpha) -> bar(color.copy(alpha = alpha), from, wide, y, 4f + grow) }
    }
    bar(Palette.shine, from, wide, y, 4f)
}

private fun DrawScope.bar(color: Color, from: Float, wide: Float, y: Float, thick: Float) {
    val high = thick.dp.toPx()
    val out = (high - 4.dp.toPx()) / 2
    drawRoundRect(color, Offset(from - out, y - high / 2), Size(wide + 2 * out, high), CornerRadius(high / 2))
}

private const val HALO_WIDTH = 0.72f
private val HALOES = listOf(12f to 0.14f, 6f to 0.3f, 2.5f to 0.6f)

/** Letters with a light behind them. */
@Composable
fun TextStyle.lit(color: Color): TextStyle {
    if (Performance.lowPower) return this
    val reach = with(LocalDensity.current) { 24.dp.toPx() }
    return copy(shadow = Shadow(color.copy(alpha = 0.95f), blurRadius = reach))
}
