package hu.partygames.ui.designsystem

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import kotlin.time.TimeSource

/** Everything behind the words moves the same way: this slowly, and no further than this. */
private const val DRIFT_MILLIS = 32_000
private const val ROCK = 1.2f
private val SWAY = 5.dp

/** So much larger than the page, so that no edge shows while the city moves. */
private const val CITY_SPARE = 1.05f
private const val CITY_BREATH = 0.012f

/** From this width on the picture drawn for a wide window is the right one. */
private val WIDE_FROM = 600.dp
private const val BURST_MILLIS = 9_000
private const val BURST_STRENGTH = 0.45f
private const val SMALLEST = 0.35f

private fun wave(at: Float) = sin(2 * PI * at).toFloat()

private val Started = TimeSource.Monotonic.markNow()

/** The slow clock of all backgrounds. It goes on from screen to screen; it stands with reduced motion or low power. */
@Composable
internal fun rememberDrift(): State<Float>? {
    if (Performance.lowPower || LocalReducedMotion.current) return null
    val from = remember { Started.elapsedNow().inWholeMilliseconds % DRIFT_MILLIS / DRIFT_MILLIS.toFloat() }
    val turn = infiniteRepeatable<Float>(tween(DRIFT_MILLIS, easing = LinearEasing))
    return rememberInfiniteTransition(label = "drift").animateFloat(from, from + 1f, turn, label = "drift")
}

/** Floats a little, each figure at its own [pace] so that they never move together. */
internal fun Modifier.drifting(clock: State<Float>?, pace: Float, tilt: Float, strength: () -> Float) = graphicsLayer {
    alpha = strength()
    val at = clock?.value ?: 0f
    val still = clock == null
    translationX = if (still) 0f else wave(at + pace) * SWAY.toPx()
    translationY = if (still) 0f else wave(at + pace * 2) * SWAY.toPx()
    rotationZ = tilt + if (still) 0f else wave(at + pace * 3) * ROCK
}

/** The city sways just as softly as the figures do. */
@Composable
internal fun BoxScope.CityPicture(city: City) {
    val clock = rememberDrift()
    BoxWithConstraints(Modifier.matchParentSize()) {
        val cut = if (maxWidth < WIDE_FROM) "city" else "wide"
        Image(
            picture("${cut}_${city.name.lowercase()}"),
            contentDescription = null,
            Modifier.fillMaxSize().graphicsLayer {
                val at = clock?.value ?: 0f
                val near = CITY_SPARE + CITY_BREATH * wave(at)
                scaleX = near
                scaleY = near
                translationX = SWAY.toPx() * wave(at * 2)
            },
            alignment = Alignment.TopCenter,
            contentScale = ContentScale.Crop,
        )
    }
}

/** Where a firework goes off, as parts of the width and in dp from the top, how large, and when. */
private class Burst(val x: Float, val y: Int, val size: Int, val at: Float)

private val Bursts = listOf(
    Burst(-0.36f, 60, 250, 0f),
    Burst(0.34f, 20, 300, 0.35f),
    Burst(0f, 170, 220, 0.62f),
    Burst(-0.3f, 330, 200, 0.8f),
    Burst(0.38f, 300, 230, 0.15f),
)

/** Fireworks over the city: each opens, hangs in the air and fades, one after the other. */
@Composable
internal fun BoxScope.Fireworks() {
    val clock = rememberLoop(BURST_MILLIS)
    val still = Performance.lowPower || LocalReducedMotion.current
    val spark = picture("art_spark")
    Box(Modifier.matchParentSize(), Alignment.TopCenter) {
        Bursts.forEach { burst ->
            Image(
                spark,
                contentDescription = null,
                Modifier.offset(y = burst.y.dp).requiredSize(burst.size.dp).graphicsLayer {
                    // Standing still, all of them hang in the air half open.
                    val age = if (still) (1 + burst.at) / 3 else (clock.value + burst.at) % 1f
                    val open = SMALLEST + (1 - SMALLEST) * sin(age * PI / 2).toFloat()
                    scaleX = open
                    scaleY = open
                    alpha = sin(age * PI).toFloat() * BURST_STRENGTH
                    // The layer is as wide as the picture, so the way is counted from its size.
                    translationX = burst.x * 400.dp.toPx()
                },
            )
        }
    }
}
