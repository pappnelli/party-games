package hu.partygames.ui.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.RadialGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// The one source of every colour, size and timing.

/** Surfaces, text and the neon colours. Nothing is pure white or pure black. */
object Palette {
    val deep = Color(0xFF100611)
    val bg = Color(0xFF170A18)
    val surf = Color(0xFF2A1029)
    val surf2 = Color(0xFF371737)
    val surf3 = Color(0xFF47234A)
    val line = Color(0x29FFF0EB)
    val line2 = Color(0x52FFF0EB)
    val tx = Color(0xFFFFF3E8)
    val tx2 = Color(0xFFECD2D8)
    val tx3 = Color(0xFFCBA9B8)
    val ink = Color(0xFF2A0A1E)
    val err = Color(0xFFFF6A6A)
    val pink = Color(0xFFFF4F8F)
    val violet = Color(0xFFA56BFF)
    val orange = Color(0xFFFFB13D)
    val coral = Color(0xFFFF5A4D)
    val teal = Color(0xFF25D6C3)
    val blue = Color(0xFF4D7DFF)
    val yellow = Color(0xFFFFE09A)
    val amber = Color(0xFFFF9A56)
    val green = Color(0xFFA5DE6B)
    val magenta = Color(0xFFFF6AD5)
    val gold = Color(0xFFFFD07A)

    /** The quiet line under a screen title. */
    val blush = Color(0xFFFFD9DE)

    /** Shade over what a dialog covers. */
    val scrim = Color(0x9E120614)

    /** The warm shade laid over a picture so that words can be read on it. */
    val plum = Color(0xFF5A1048)

    /** One colour per finger zone; the name in it says who it is too. */
    val zones = listOf(Color(0xFFD6336C), Color(0xFF1C7ED6), Color(0xFF2F9E44), Color(0xFFE8590C))
    val shine = Color(0xFFFFF3DD)
    val shadow = Color(0xFF0C040D)
    val fieldFill = Color(0xFF2A1029)
    val fieldLine = Color(0xFFA98795)

    /** Each player's own light, in the order they sit. */
    val lights = listOf(orange, teal, pink, violet, Color(0xFF6F98FF), green, Color(0xFFFF8566), yellow)
}

/** A CSS `linear-gradient(<angle>deg, ...)` over whatever size it paints. */
class CssGradient(private val angle: Float, private val colors: List<Color>, private val stops: List<Float>? = null) :
    ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val radians = angle * PI.toFloat() / HALF_TURN
        val x = sin(radians)
        val y = -cos(radians)
        val half = (abs(size.width * x) + abs(size.height * y)) / 2
        val centre = Offset(size.width / 2, size.height / 2)
        val reach = Offset(x * half, y * half)
        return LinearGradientShader(centre - reach, centre + reach, colors, stops)
    }

    private companion object {
        const val HALF_TURN = 180f
    }
}

/** A light in a corner of whatever it paints; [x], [y] and [reach] are shares of its size. */
internal class SpotLight(
    private val color: Color,
    private val x: Float,
    private val y: Float,
    private val reach: Float,
) : ShaderBrush() {
    override fun createShader(size: Size): Shader = RadialGradientShader(
        Offset(size.width * x, size.height * y),
        (size.width * reach).coerceAtLeast(1f),
        listOf(color, color.copy(alpha = 0f)),
    )
}

private const val DIAGONAL = 135f

/** A colour role: its two ends, the glow it throws and the diagonal brush over it. */
data class Accent(val from: Color, val to: Color) {
    val glow: Color get() = from
    val brush: Brush get() = CssGradient(DIAGONAL, listOf(from, to))
    val colors: List<Color> get() = listOf(from, to)
}

object Accents {
    /** Main action and the question decks. */
    val pink = Accent(Palette.pink, Palette.violet)

    /** Quick, music and board. */
    val orange = Accent(Palette.orange, Palette.coral)

    /** Roles and getting to know. */
    val violet = Accent(Palette.violet, Palette.magenta)

    /** Selection, focus, scale and writing. */
    val teal = Accent(Palette.teal, Palette.blue)

    /** Drawing. */
    val yellow = Accent(Palette.yellow, Palette.amber)

    /** Cards and companions, success. */
    val green = Accent(Palette.green, Palette.teal)

    /** Only VIP, awards and jackpots. */
    val gold = Accent(Palette.gold, Palette.orange)
}

/** Spacing on a 4 dp grid. */
object Spacing {
    val tiny = 4.dp
    val small = 8.dp
    val medium = 12.dp
    val large = 16.dp
    val screen = 20.dp
    val section = 24.dp
    val block = 32.dp
}

object Radii {
    val small = RoundedCornerShape(12.dp)
    val medium = RoundedCornerShape(24.dp)
    val large = RoundedCornerShape(28.dp)
    val sheet = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    val field = RoundedCornerShape(16.dp)
    val link = RoundedCornerShape(20.dp)
    val pill = RoundedCornerShape(percent = 50)
}

/** Heights of what a finger hits; nothing is smaller than [touch]. */
object Heights {
    val touch = 48.dp
    val field = 56.dp
    val secondary = 48.dp
    val button = 56.dp

    /** A chip is drawn this high; Compose still gives the finger 48 dp. */
    val chip = 44.dp
}

/** Timings in milliseconds and the three curves. */
object Motion {
    const val TAP = 120
    const val BASE = 220
    const val SCREEN = 320
    const val BIG = 600
    const val BOOM = 900
    val out = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
    val spring = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
    val exit = CubicBezierEasing(0.4f, 0f, 1f, 1f)
}

/** Each game family gets its own accent, so players recognise it at a glance. */
object FamilyColors {
    val questionDeck = Palette.pink
    val quick = Palette.orange
    val writeAndVote = Palette.teal
    val hiddenRole = Palette.violet
    val drawing = Palette.yellow
    val cards = Palette.green
}

/** The accent a family colour belongs to. */
fun accentOf(color: Color): Accent = when (color) {
    Palette.orange -> Accents.orange
    Palette.violet -> Accents.violet
    Palette.teal -> Accents.teal
    Palette.yellow -> Accents.yellow
    Palette.green -> Accents.green
    Palette.gold -> Accents.gold
    else -> Accents.pink
}

internal val PartyShapes = Shapes(
    extraSmall = Radii.small,
    small = Radii.small,
    medium = Radii.medium,
    large = Radii.large,
    extraLarge = Radii.large,
)
