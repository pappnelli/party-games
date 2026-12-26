package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.PartyIcon

/** The signs the card games write on their faces, drawn with the app's icons. */
private val PipIcons = mapOf(
    "♠" to "spade",
    "♥" to "heart",
    "♦" to "diamond",
    "♣" to "club",
    "🌰" to "acorn",
    "🔔" to "bell",
    "🍃" to "leaf",
    "⇄" to "arrows-clockwise",
    "⊘" to "prohibit",
    "★" to "star",
)

/** The suits of the colour deck are just their colour. */
private val Dots = setOf("🔴", "🟡", "🟢", "🔵")
private val Red = setOf("♥", "♦")

/** A sign on a card: an icon, a dot of the card's colour, or else the words themselves. */
@Composable
internal fun CardPip(sign: String, ink: Color, size: Dp, style: TextStyle, modifier: Modifier = Modifier) {
    val icon = PipIcons[sign]
    val named = modifier.semantics { contentDescription = sign }
    when {
        icon != null -> Box(named) {
            PartyIcon(icon, grad = if (sign in Red) IconGrad.PINK else IconGrad.INK, size = size)
        }

        sign in Dots -> Box(named.size(size).background(ink, CircleShape))

        else -> Text(sign, modifier, color = ink, style = style)
    }
}
