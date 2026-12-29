package hu.partygames.ui.designsystem

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * The turquoise ring around whatever the keyboard or the remote control stands on. A dark line inside it keeps
 * it visible on a turquoise button too.
 * A mouse or a finger knows where it is, so it gets no ring.
 * Pressing is shown by [pressable], so this draws nothing for it.
 */
internal object FocusRing : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = RingNode(interactionSource)

    override fun equals(other: Any?) = other === this

    override fun hashCode() = -1
}

private class RingNode(private val source: InteractionSource) :
    Modifier.Node(),
    DrawModifierNode {
    private var focused = false

    /** The mouse or a finger brought the focus here, not the keyboard. */
    private var touched = false

    override fun onAttach() {
        coroutineScope.launch {
            source.interactions.collect { interaction ->
                when (interaction) {
                    is FocusInteraction.Focus -> focused = true

                    is FocusInteraction.Unfocus -> {
                        focused = false
                        touched = false
                    }

                    is PressInteraction.Press -> touched = touched || !interaction.byKey()

                    // Pressed without taking the focus: the keyboard may still come here later.
                    is PressInteraction.Release, is PressInteraction.Cancel -> touched = touched && focused
                }
                invalidateDraw()
            }
        }
    }

    /** The keyboard always presses the very middle. */
    private fun PressInteraction.Press.byKey(): Boolean {
        val size = requireLayoutCoordinates().size
        return (pressPosition - Offset(size.width / 2f, size.height / 2f)).getDistance() < 1f
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (!focused || touched) return
        ring(Palette.teal, 1.5.dp.toPx(), 3.dp.toPx())
        ring(Palette.bg, 4.dp.toPx(), 2.dp.toPx())
    }

    private fun ContentDrawScope.ring(color: Color, inset: Float, width: Float) {
        val inner = Size(size.width - inset * 2, size.height - inset * 2)
        val corner = minOf(inner.height / 2, 18.dp.toPx())
        drawRoundRect(color, Offset(inset, inset), inner, CornerRadius(corner), style = Stroke(width))
    }
}
