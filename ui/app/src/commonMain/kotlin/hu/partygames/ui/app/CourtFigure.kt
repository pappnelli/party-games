package hu.partygames.ui.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import hu.partygames.ui.designsystem.Palette

private val Gold = Palette.amber
private const val WIDTH = 34
private const val HEIGHT = 24
private const val JACK = 1
private const val QUEEN = 2

/** The figure of a court card: a feathered cap, a tiara or a crown. Coordinates are parts of the canvas. */
@Composable
internal fun CourtFigure(court: Int, ink: Color) {
    Canvas(Modifier.size(WIDTH.dp, HEIGHT.dp)) {
        when (court) {
            JACK -> cap(ink)
            QUEEN -> tiara(ink)
            else -> crown(ink)
        }
    }
}

private fun DrawScope.shape(colour: Color, vararg points: Pair<Float, Float>) {
    val path = Path()
    points.forEachIndexed { index, (x, y) ->
        if (index == 0) {
            path.moveTo(x * size.width, y * size.height)
        } else {
            path.lineTo(x * size.width, y * size.height)
        }
    }
    path.close()
    drawPath(path, colour)
}

private fun DrawScope.jewel(x: Float, y: Float, colour: Color) =
    drawCircle(colour, radius = size.height * 0.09f, center = Offset(x * size.width, y * size.height))

private fun DrawScope.band(colour: Color) = drawRect(
    colour,
    topLeft = Offset(size.width * 0.12f, size.height * 0.76f),
    size = Size(size.width * 0.76f, size.height * 0.18f),
)

private fun DrawScope.crown(ink: Color) {
    shape(
        Gold,
        0.12f to 0.76f,
        0.08f to 0.2f,
        0.32f to 0.48f,
        0.5f to 0.08f,
        0.68f to 0.48f,
        0.92f to 0.2f,
        0.88f to 0.76f,
    )
    band(ink)
    jewel(0.08f, 0.17f, ink)
    jewel(0.5f, 0.09f, ink)
    jewel(0.92f, 0.17f, ink)
}

private fun DrawScope.tiara(ink: Color) {
    shape(
        Gold,
        0.12f to 0.76f,
        0.18f to 0.48f,
        0.3f to 0.6f,
        0.5f to 0.22f,
        0.7f to 0.6f,
        0.82f to 0.48f,
        0.88f to 0.76f,
    )
    band(Gold)
    jewel(0.18f, 0.4f, ink)
    jewel(0.5f, 0.15f, ink)
    jewel(0.82f, 0.4f, ink)
    jewel(0.5f, 0.66f, ink)
}

private fun DrawScope.cap(ink: Color) {
    shape(Gold, 0.62f to 0.5f, 0.95f to 0.05f, 0.82f to 0.55f)
    shape(ink, 0.14f to 0.76f, 0.24f to 0.38f, 0.5f to 0.28f, 0.76f to 0.42f, 0.86f to 0.76f)
    band(Gold)
}
