package hu.partygames.ui.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/** The icon names a puzzle is written with, or null if it is ordinary text, such as a player's own card. */
fun iconNames(puzzle: String): List<String>? = puzzle.trim().split(' ').filter { it.isNotEmpty() }.takeIf { names ->
    names.isNotEmpty() && names.all { it in PhosphorIcons }
}

/** A picture puzzle: the signs side by side in a lit frame. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Rebus(icons: List<String>, small: Boolean = false) {
    val grads = listOf(IconGrad.TEAL, IconGrad.PINK, IconGrad.YELLOW, IconGrad.VIOLET, IconGrad.GREEN)
    FlowRow(
        Modifier.fillMaxWidth().glow(Palette.orange, Radii.large, Glow.HINT)
            .background(Palette.bg.copy(alpha = 0.8f), Radii.large)
            .border(2.dp, Palette.orange.copy(alpha = 0.6f), Radii.large).padding(Spacing.large),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        icons.forEachIndexed { index, icon ->
            IconBox(icon, grads[index % grads.size], if (small) 58.dp else 86.dp)
        }
    }
}

private const val WAVE_MILLIS = 700
private const val BARS = 13

/** Bouncing bars while somebody hums; still when motion is reduced. */
@Composable
fun Wave() {
    val beat by rememberLoop(WAVE_MILLIS, back = true)
    Canvas(Modifier.fillMaxWidth().height(92.dp).clearAndSetSemantics {}) {
        val bar = 10.dp.toPx()
        val gap = 7.dp.toPx()
        val from = (size.width - BARS * bar - (BARS - 1) * gap) / 2
        repeat(BARS) { index ->
            // Neighbours are out of step, so the row ripples.
            val step = index * BAR_STEP % 1f
            val high = size.height * (LOWEST + (1f - LOWEST) * abs(step - beat))
            drawRoundRect(
                Accents.orange.brush,
                Offset(from + index * (bar + gap), (size.height - high) / 2),
                Size(bar, high),
                CornerRadius(bar / 2),
            )
        }
    }
}

private const val BAR_STEP = 0.37f
private const val LOWEST = 0.25f
