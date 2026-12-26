package hu.partygames.ui.designsystem

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/** The system setting or the app's own switch: nothing repeats and nothing flies about. */
val LocalReducedMotion = staticCompositionLocalOf { false }

/** The four levels of light; only one thing on a screen may be a [SPOTLIGHT]. */
enum class Glow(internal val near: Dp, internal val far: Dp, internal val strength: Float) {
    NONE(0.dp, 0.dp, 0f),
    HINT(0.dp, 12.dp, 0.3f),
    LIT(4.dp, 26.dp, 0.55f),
    SPOTLIGHT(8.dp, 64.dp, 0.75f),
}

/** The app's own "low power" switch: no soft shadows, which are the dearest thing to draw. */
object Performance {
    var lowPower by mutableStateOf(false)
}

/** The neon light around a shape; put it before the background. */
fun Modifier.glow(color: Color, shape: Shape, level: Glow = Glow.LIT): Modifier {
    if (level == Glow.NONE || Performance.lowPower) return this
    val far = dropShadow(shape, Shadow(radius = level.far, color = color.copy(alpha = level.strength)))
    return if (level.near == 0.dp) far else far.dropShadow(shape, Shadow(radius = level.near, color = color))
}

/** The deep shadow that lifts a panel off the background. */
fun Modifier.lifted(shape: Shape): Modifier = if (Performance.lowPower) {
    this
} else {
    dropShadow(
        shape,
        Shadow(radius = 34.dp, color = Palette.shadow.copy(alpha = 0.45f), offset = DpOffset(0.dp, 14.dp)),
    )
}

/**
 * A value running from 0 to 1 over and over; it stays at [still] with reduced motion.
 * Read it while drawing, so that it does not recompose.
 */
@Composable
fun rememberLoop(millis: Int, back: Boolean = false, still: Float = 0f): State<Float> {
    if (LocalReducedMotion.current) return remember(still) { mutableStateOf(still) }
    return rememberInfiniteTransition(label = "loop").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(millis, easing = LinearEasing),
            if (back) RepeatMode.Reverse else RepeatMode.Restart,
        ),
        label = "loop",
    )
}

/** Sinks a little while a finger is on it, within 120 ms. */
@Composable
fun Modifier.pressable(source: InteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val still = LocalReducedMotion.current
    val scale by animateFloatAsState(
        if (pressed) PRESSED_SCALE else 1f,
        if (still) snap() else tween(Motion.TAP, easing = Motion.out),
        label = "press",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
        alpha = if (pressed) PRESSED_ALPHA else 1f
    }
}

private const val PRESSED_SCALE = 0.97f
private const val PRESSED_ALPHA = 0.85f
