package hu.partygames.ui.designsystem

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

private const val CITY_MILLIS = 46_000
private const val CITY_BREATH = 0.035f
private const val FIGURE_MILLIS = 19_000
private const val ROCK = 2.5f
private const val BURST_MILLIS = 5_200
private const val BURST_STRENGTH = 0.55f
private const val SMALLEST = 0.35f

private fun wave(at: Float) = sin(2 * PI * at).toFloat()

/** The slow clock the soft figures float on; it stands still with reduced motion or low power. */
@Composable
internal fun rememberDrift(): State<Float>? =
    if (Performance.lowPower || LocalReducedMotion.current) null else rememberLoop(FIGURE_MILLIS)

/** Floats a little, each figure at its own [pace] so that they never move together. */
internal fun Modifier.drifting(clock: State<Float>?, pace: Float, tilt: Float, strength: () -> Float) = graphicsLayer {
    alpha = strength()
    val at = clock?.value ?: 0f
    val still = clock == null
    translationX = if (still) 0f else wave(at + pace) * 7.dp.toPx()
    translationY = if (still) 0f else wave(at + pace * 2) * 10.dp.toPx()
    rotationZ = tilt + if (still) 0f else wave(at + pace * 3) * ROCK
}

/** The city breathes: it comes nearer and goes away again, too slowly to be noticed as a movement. */
@Composable
internal fun BoxScope.CityPicture(city: City) {
    val clock = if (Performance.lowPower) null else rememberLoop(CITY_MILLIS)
    Image(
        picture("city_${city.name.lowercase()}"),
        contentDescription = null,
        Modifier.matchParentSize().graphicsLayer {
            val near = 1f + CITY_BREATH + CITY_BREATH * wave(clock?.value ?: 0f)
            scaleX = near
            scaleY = near
        },
        alignment = Alignment.TopCenter,
        contentScale = ContentScale.Crop,
    )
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
