package hu.partygames.ui.designsystem

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.partygames.ui.designsystem.res.Res
import hu.partygames.ui.designsystem.res.allDrawableResources
import org.jetbrains.compose.resources.painterResource

/** The evenings the app wanders through. Their names are never shown; [accent] is the light of their buttons. */
enum class City(val accent: Accent) {
    MIAMI(Accent(Color(0xFFFF4F93), Color(0xFFFF9A56))),
    TOKYO(Accent(Color(0xFFFF3F7D), Color(0xFFFF7A5C))),
    IBIZA(Accent(Color(0xFFFF7A4D), Color(0xFFFFC65A))),
    BERLIN(Accent(Color(0xFFFF3D5A), Color(0xFFFF6A8D))),
    VEGAS(Accent(Color(0xFFFF5F7A), Color(0xFFFFC04A))),
    NEWYORK(Accent(Color(0xFFFFB52E), Color(0xFFFF7F50))),
    MONACO(Accent(Color(0xFFFF6A88), Color(0xFFFFD07A))),
    BUDAPEST(Accent(Color(0xFFFF7D4A), Color(0xFFFFC259))),
    LONDON(Accent(Color(0xFFFF5470), Color(0xFFFFB45E))),
    PARIS(Accent(Color(0xFFFF5E93), Color(0xFFFFC27A))),
    RIO(Accent(Color(0xFFFF4F7F), Color(0xFFFFB63F))),
    MEXICO(Accent(Color(0xFFFF4A8A), Color(0xFFFF9D2E))),
}

/**
 * What stands behind a screen: a city in the evening or, around a game, that game's own [picture],
 * large and soft over its colours.
 *
 * @param others more figures of the game's theme, which stand around it and take its place now and then.
 * @param festive with fireworks over the city, for the end of the evening.
 * @param zoom how large the picture is.
 * @param centre how far down its middle is.
 */
@Immutable
data class Scene(
    val city: City,
    val picture: String? = null,
    val others: List<String> = emptyList(),
    val zoom: Float = 2.7f,
    val centre: Dp = 205.dp,
    val festive: Boolean = false,
)

val LocalScene = staticCompositionLocalOf { Scene(City.MIAMI) }

/** The light of the buttons and the chosen words on this screen. */
val sceneAccent: Accent
    @Composable get() = LocalScene.current.city.accent

@Composable
internal fun picture(name: String) = painterResource(Res.allDrawableResources.getValue(name))

/**
 * Paints the scene.
 *
 * @param quiet darkens the top too, for a screen whose words begin right there.
 * @param beat changes with every card or round of a game.
 * @param room how high the empty space above the words is; read while drawing.
 */
@Composable
internal fun BoxScope.Backdrop(scene: Scene, night: Boolean, quiet: Boolean, beat: String?, room: () -> Dp) {
    if (night) {
        // Dark and quiet, so nobody can read a choice off a lit face.
        Box(
            Modifier.matchParentSize().background(Palette.bg).drawBehind {
                val reach = 420.dp.toPx()
                val top = Offset(size.width / 2, 0f)
                val haze = listOf(Palette.blue.copy(alpha = 0.18f), Color.Transparent)
                drawCircle(Brush.radialGradient(haze, top, reach), reach, top)
            },
        )
        return
    }
    if (scene.picture != null) {
        Figures(scene, beat, room)
        return
    }
    CityPicture(scene.city)
    // A page that begins at the top needs a dark top; a low one only a little shade where its words start.
    val shade = if (quiet) listOf(0.76f, 0.6f, 0.45f) else listOf(0f, 0.1f, 0.5f, 0.3f, 0.2f)
    Box(
        Modifier.matchParentSize().background(Brush.verticalGradient(shade.map { Color(0xFF220A22).copy(alpha = it) })),
    )
    if (scene.festive) Fireworks()
}

/** The small picture of a game on its tile. */
@Composable
internal fun TilePicture(name: String, modifier: Modifier) {
    Image(picture("tile_$name"), contentDescription = null, modifier, contentScale = ContentScale.Crop)
}
