package hu.partygames.app

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.text.TextLayoutResult
import java.io.File

/**
 * The measurable lines of the design's checklist, on whatever is on the screen: touch targets of at least
 * 48 dp, letters of at least 11 sp, and no text cut off. What fails is listed in build/ui-audit.txt.
 */
fun SemanticsNodeInteractionsProvider.audit(screen: String, density: Float) {
    val found = mutableListOf<String>()
    onAllNodes(hasClickAction()).fetchSemanticsNodes().forEach { node ->
        // A node half scrolled away reports only what shows of it.
        if (node.boundsInRoot.height < node.size.height - 1) return@forEach
        val touch = node.touchBoundsInRoot
        val width = maxOf(node.size.width.toFloat(), touch.width) / density
        val height = maxOf(node.size.height.toFloat(), touch.height) / density
        if (width < MIN_TOUCH || height < MIN_TOUCH) found += "touch ${width.toInt()}x${height.toInt()} ${node.words()}"
    }
    onAllNodes(hasText("", substring = true), useUnmergedTree = true).fetchSemanticsNodes().forEach { node ->
        val layouts = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
        val layout = layouts.firstOrNull() ?: return@forEach
        val size = layout.layoutInput.style.fontSize
        // Measured as drawn, so that letters that shrink to fit under a large font are not mistaken.
        val drawn = with(layout.layoutInput.density) { if (size.isSp) size.toDp().value else MIN_LETTERS }
        if (drawn < MIN_LETTERS) found += "small $drawn ${node.words()}"
        if (layout.cutOff()) found += "cut ${node.words()} ${layout.size} ${layout.multiParagraph.height.toInt()}"
    }
    if (found.isNotEmpty()) File("build/ui-audit.txt").appendText(found.joinToString("") { "$screen: $it\n" })
}

/** Tight line heights count as overflow for Compose; only missing letters matter here. */
private fun TextLayoutResult.cutOff(): Boolean {
    val lines = 0 until lineCount
    val missing = lines.any(::isLineEllipsized) || getLineEnd(lineCount - 1) < layoutInput.text.length
    val wide = lines.any { getLineRight(it) - getLineLeft(it) > size.width + 1 }
    val tall = multiParagraph.height - size.height > size.height / (lineCount * 3f)
    return missing || wide || tall
}

private fun SemanticsNode.words(): String {
    val texts = config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }
    val label = config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")
    return "\"${(texts ?: label ?: children.firstNotNullOfOrNull { it.words() }.orEmpty()).take(WORDS)}\""
}

private const val MIN_TOUCH = 47.5f
private const val MIN_LETTERS = 11f
private const val WORDS = 50
