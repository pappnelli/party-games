package hu.partygames.ui.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val GRID = 256f
private const val PALE = 0.28f
private const val HALO = 0.45f
private val SIGN = 28.dp

/** Signs that are nothing but a line; the duotone set would fill them in. */
private val Lines = mapOf(
    "x" to "M64 64L192 192M192 64L64 192",
    "caret-left" to "M160 48L80 128L160 208",
    "caret-right" to "M96 48L176 128L96 208",
)
private const val LINE = 18f

/** The names [PartyIcon] can draw. */
val PartyIconNames: Set<String> get() = PhosphorIcons.keys

private fun pathOf(data: String): Path = PathParser().parsePathString(data).toPath()

private fun diagonal(path: Path, colors: List<Color>): Brush {
    val bounds = path.getBounds()
    return Brush.linearGradient(colors, bounds.topLeft, Offset(bounds.right, bounds.bottom))
}

/**
 * A Phosphor duotone icon: a pale fill under a solid outline, both in one gradient.
 *
 * A small one is a sign beside words and has their colour; only a large one keeps the gradient [grad].
 *
 * @param description what a screen reader says; null if a label stands next to it.
 * @param glow only for a winner, fire, the bomb and a role.
 */
@Composable
fun PartyIcon(
    name: String,
    modifier: Modifier = Modifier,
    grad: IconGrad = IconGrad.PINK,
    size: Dp = 24.dp,
    glow: Boolean = false,
    description: String? = null,
) {
    val line = remember(name) { Lines[name]?.let(::pathOf) }
    val glyph = PhosphorIcons[name]
    val paths = remember(name) { glyph?.let { pathOf(it.pale) to pathOf(it.solid) } }
    val quiet = size <= SIGN && grad != IconGrad.INK && grad != IconGrad.GOLD
    val colors = (if (quiet) IconGrad.LIGHT else grad).colors
    val label = if (description == null) Modifier else Modifier.semantics { contentDescription = description }
    Canvas(modifier.size(size).then(label)) {
        if (line != null) {
            scale(this.size.width / GRID, pivot = Offset.Zero) {
                val pen = Stroke(LINE, cap = StrokeCap.Round, join = StrokeJoin.Round)
                drawPath(line, colors.first(), style = pen)
            }
            return@Canvas
        }
        val (pale, solid) = paths ?: return@Canvas
        if (glow) {
            val halo = listOf(grad.colors.first().copy(alpha = HALO), Color.Transparent)
            drawCircle(Brush.radialGradient(halo, center, this.size.width), this.size.width)
        }
        scale(this.size.width / GRID, pivot = Offset.Zero) {
            drawPath(pale, diagonal(pale, colors), alpha = PALE)
            drawPath(solid, diagonal(solid, colors))
        }
    }
}
