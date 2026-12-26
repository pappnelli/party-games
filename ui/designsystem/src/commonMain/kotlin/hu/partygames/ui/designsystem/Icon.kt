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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val GRID = 256f
private const val PALE = 0.28f
private const val HALO = 0.45f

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
    val glyph = PhosphorIcons[name]
    val paths = remember(name) { glyph?.let { pathOf(it.pale) to pathOf(it.solid) } }
    val label = if (description == null) Modifier else Modifier.semantics { contentDescription = description }
    Canvas(modifier.size(size).then(label)) {
        val (pale, solid) = paths ?: return@Canvas
        if (glow) {
            val halo = listOf(grad.colors.first().copy(alpha = HALO), Color.Transparent)
            drawCircle(Brush.radialGradient(halo, center, this.size.width), this.size.width)
        }
        scale(this.size.width / GRID, pivot = Offset.Zero) {
            drawPath(pale, diagonal(pale, grad.colors), alpha = PALE)
            drawPath(solid, diagonal(solid, grad.colors))
        }
    }
}
