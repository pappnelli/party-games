package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.games.online.table.ChainLink
import hu.partygames.games.online.table.GIF_SIZE
import hu.partygames.games.online.table.GifPart
import hu.partygames.games.online.table.gifOfParts
import hu.partygames.ui.designsystem.Palette

private const val MARGIN = 24
private const val DARK = 0.5f

/** The sentence as black pixels on an empty card. */
private fun card(measurer: TextMeasurer, sentence: String): GifPart.Card {
    val bitmap = ImageBitmap(GIF_SIZE, GIF_SIZE)
    val style = TextStyle(color = Palette.ink, fontSize = 28.sp, textAlign = TextAlign.Center)
    val width = GIF_SIZE - 2 * MARGIN
    // One pixel per point, whatever the screen of the phone is.
    val text = measurer.measure(sentence, style, constraints = Constraints.fixedWidth(width), density = Density(1f))
    val size = Size(GIF_SIZE.toFloat(), GIF_SIZE.toFloat())
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bitmap), size) {
        drawRect(Palette.tx)
        val top = maxOf(MARGIN.toFloat(), (GIF_SIZE - text.size.height) / 2f)
        drawText(text, topLeft = Offset(MARGIN.toFloat(), top))
    }
    val pixels = bitmap.toPixelMap()
    return GifPart.Card(BooleanArray(GIF_SIZE * GIF_SIZE) { pixels[it % GIF_SIZE, it / GIF_SIZE].red < DARK })
}

/** Saves a finished chain, sentences and drawings, as one animation. */
@Composable
internal fun SaveChain(chain: List<ChainLink>, language: Language) {
    val platform = LocalPlatform.current
    val measurer = rememberTextMeasurer()
    SecondaryButton(LocalizedText("Az egész lánc GIF-ben", "Save the whole chain as GIF")[language]) {
        val parts = chain.map { link -> link.sentence?.let { card(measurer, it) } ?: GifPart.Sketch(link.art) }
        platform.shareFile(gifOfParts(parts), "lanc.gif", "image/gif")
    }
}
