package hu.partygames.ui.designsystem

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.random.Random

/** One soft figure: [x] and [y] say where its middle is, as a part of the width and in dp from the top. */
@Immutable
private class Figure(val name: String, val x: Float, val y: Dp, val size: Dp, val tilt: Float)

/** One look of a game's background: the large figure, the small ones around it and the colours behind them. */
@Immutable
private class Look(val large: Figure, val small: List<Figure>)

private const val ART = 156

/** So many cards or rounds go by before other figures come. */
private const val BEATS = 3
private const val FADE_MILLIS = 2_600
private const val SMALL_ONES = 5
private const val LEAN = 16f
private const val SWAY = 0.09f

/** The large figure and the small ones: how strong they are behind words, and with nothing in front of them. */
private const val LARGE_FAINT = 0.16f
private const val LARGE_CLEAR = 0.9f
private const val SMALL_FAINT = 0.1f
private const val SMALL_CLEAR = 0.5f

/** This much empty space above the words shows the whole picture; none of it hides the picture. */
private val ROOM_FOR_PICTURE = 220.dp

/** Up to this size a figure has its own cut, so that it is exactly as soft as the large one and the city. */
private val SMALL_CUT = 200.dp

/** The line of the title, which the empty space begins under. */
private val HEADER = 64.dp

/** Where a small figure may stand: along both sides, clear of the large one and of the title. */
private val Places = listOf(
    0.08f to 96,
    0.93f to 120,
    0.05f to 350,
    0.95f to 385,
    0.24f to 480,
    0.76f to 510,
    0.5f to 610,
)

/** The first look shows the picture known from the game's tile; the later ones are drawn from the whole theme. */
private fun Scene.look(before: Look?, luck: Random): Look {
    val own = picture.orEmpty()
    val theme = (others + own).shuffled(luck)
    val name = if (before == null) own else theme.first { it != before.large.name }
    fun around(most: Float) = (luck.nextFloat() * 2 - 1) * most
    val still = others.isEmpty()
    val large = Figure(
        name,
        x = 0.5f + if (still) 0f else around(SWAY),
        y = centre,
        size = (ART * zoom).dp,
        tilt = if (still) 0f else around(LEAN / 2),
    )
    val rest = theme.filter { it != name }
    if (rest.isEmpty()) return Look(large, emptyList())
    val small = Places.shuffled(luck).take(SMALL_ONES).mapIndexed { index, (x, y) ->
        Figure(rest[index % rest.size], x + around(SWAY / 2), y.dp, (luck.nextInt(96, 150)).dp, around(LEAN))
    }
    return Look(large, small)
}

/**
 * The figures of the running game, large and soft over their colours, floating slowly. They change together with the
 * game, after every third [beat], so never while somebody is reading; before and after the game they stay.
 */
@Composable
internal fun BoxScope.Figures(scene: Scene, beat: String?, room: () -> Dp) {
    val luck = remember(scene) { Random(Random.nextInt()) }
    var look by remember(scene) { mutableStateOf(scene.look(null, luck)) }
    val seen = remember(scene) { mutableSetOf<String>() }
    LaunchedEffect(scene, beat) {
        val another = beat != null && seen.add(beat) && seen.size > BEATS
        if (another && scene.others.isNotEmpty()) {
            seen.clear()
            seen.add(beat.orEmpty())
            look = scene.look(look, luck)
        }
    }
    val clock = rememberDrift()
    Crossfade(look, Modifier.matchParentSize(), tween(FADE_MILLIS), label = "figures") { shown ->
        BoxWithConstraints(Modifier.fillMaxSize().clipToBounds(), Alignment.TopStart) {
            Image(
                picture("haze_${shown.large.name}"),
                contentDescription = null,
                Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds,
            )
            shown.small.forEachIndexed { index, figure ->
                // One that would stand behind words is only a shadow of itself.
                Soft(figure, maxWidth, clock, (index + 1f) / (SMALL_ONES + 1)) {
                    if (figure.y + figure.size / 2 <
                        room() + HEADER
                    ) {
                        SMALL_CLEAR
                    } else {
                        SMALL_FAINT
                    }
                }
            }
            Soft(shown.large, maxWidth, clock, 0f) {
                LARGE_FAINT + (LARGE_CLEAR - LARGE_FAINT) * (room() / ROOM_FOR_PICTURE).coerceIn(0f, 1f)
            }
        }
    }
}

@Composable
private fun Soft(figure: Figure, width: Dp, clock: State<Float>?, pace: Float, strength: () -> Float) {
    // Counted from the middle: one wider than the page is laid out around it.
    Box(Modifier.offset(width * (figure.x - 0.5f), figure.y - figure.size / 2).fillMaxWidth(), Alignment.TopCenter) {
        Image(
            picture((if (figure.size < SMALL_CUT) "small_" else "art_") + figure.name),
            contentDescription = null,
            Modifier.requiredSize(figure.size).drifting(clock, pace, figure.tilt, strength),
        )
    }
}
