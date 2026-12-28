package hu.partygames.ui.designsystem

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.isSpecified

private const val SMALLEST = 0.5f
private const val SHRINK = 0.9f

/**
 * Text that gets smaller rather than breaking a long word in the middle, as large system letters would.
 *
 * @param lines it also gets smaller to stay within this many.
 */
@Composable
fun WholeWords(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Center,
    lines: Int = Int.MAX_VALUE,
) {
    var scale by remember(text, style) { mutableStateOf(1f) }
    Text(
        text,
        modifier,
        style = style.copy(
            fontSize = if (style.fontSize.isSpecified) style.fontSize * scale else style.fontSize,
            lineHeight = if (style.lineHeight.isSpecified) style.lineHeight * scale else style.lineHeight,
        ),
        textAlign = align,
        onTextLayout = { if (scale > SMALLEST && (it.lineCount > lines || it.breaksWord(text))) scale *= SHRINK },
    )
}

private fun TextLayoutResult.breaksWord(text: String) = (0 until lineCount - 1).any { line ->
    val end = getLineEnd(line)
    end in 1 until text.length && text[end - 1].isLetterOrDigit() && text[end].isLetterOrDigit()
}

/**
 * For drawings of a fixed size, such as a playing card, where bigger letters would run into each other.
 *
 * @param most how much the letters may still grow.
 */
@Composable
fun FixedLetters(most: Float = 1f, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, minOf(density.fontScale, most)),
        content = content,
    )
}
