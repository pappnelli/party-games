package hu.partygames.ui.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// The one source of every colour, size and timing: design/tokens.json and ds.css.

/** Surfaces, text and the neon colours. Nothing is pure white or pure black. */
object Palette {
    val deep = Color(0xFF0C0914)
    val bg = Color(0xFF120E1C)
    val surf = Color(0xFF1B1528)
    val surf2 = Color(0xFF241C34)
    val surf3 = Color(0xFF2E2442)
    val line = Color(0x1FF2EEFA)
    val line2 = Color(0x3DF2EEFA)
    val tx = Color(0xFFF7F1FB)
    val tx2 = Color(0xFFC9C0DC)
    val tx3 = Color(0xFF9A90B0)
    val ink = Color(0xFF1A0B24)
    val err = Color(0xFFFF5A6E)
    val pink = Color(0xFFFF4FA3)
    val violet = Color(0xFF9D7BFF)
    val orange = Color(0xFFFFB03D)
    val coral = Color(0xFFFF4F7B)
    val teal = Color(0xFF38E8D0)
    val blue = Color(0xFF4FA8FF)
    val yellow = Color(0xFFFFE55C)
    val amber = Color(0xFFFF8A3D)
    val green = Color(0xFF9BF26A)
    val magenta = Color(0xFFE36BFF)
    val gold = Color(0xFFFFD23F)
    val peach = Color(0xFFFFC2A8)
    val lilac = Color(0xFFD9C2FF)
    val aqua = Color(0xFFA8F5EC)
    val rose = Color(0xFFFFB8DC)

    /** The italic subtitle under a screen title. */
    val blush = Color(0xFFFFD9EC)

    /** Shade over what a dialog covers. */
    val scrim = Color(0xBD0C0914)

    /** Highlight and shadow on a jelly button or a card. */
    val plum = Color(0xFF2B1046)

    /** One colour per finger zone; the name in it says who it is too. */
    val zones = listOf(Color(0xFFD6336C), Color(0xFF1C7ED6), Color(0xFF2F9E44), Color(0xFFE8590C))
    val shine = Color(0xFFFFF4FB)
    val shadow = Color(0xFF080412)
    val fieldFill = Color(0xFF150F20)
    val fieldLine = Color(0xFF6F6588)
    val panelTop = Color(0xFF1E1730)
    val panelBottom = Color(0xFF17111F)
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
    val gold = Accent(Color(0xFFFFE27A), Color(0xFFFFB347))
}

object Gradients {
    val prism: Brush = CssGradient(
        angle = 110f,
        colors = listOf(Palette.pink, Palette.violet, Palette.blue, Palette.teal, Palette.green),
        stops = listOf(0f, 0.3f, 0.6f, 0.85f, 1f),
    )
    val miami: Brush = CssGradient(
        angle = DIAGONAL,
        colors = listOf(Palette.rose, Palette.peach, Palette.lilac, Palette.aqua),
        stops = listOf(0f, 0.35f, 0.65f, 1f),
    )

    /** Screen titles. */
    val title: Brush = CssGradient(120f, listOf(Palette.pink, Palette.magenta, Palette.violet))
    val panel: Brush = CssGradient(165f, listOf(Palette.panelTop, Palette.panelBottom))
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
    val medium = RoundedCornerShape(20.dp)
    val large = RoundedCornerShape(28.dp)
    val field = RoundedCornerShape(16.dp)
    val pill = RoundedCornerShape(percent = 50)
}

/** Heights of what a finger hits; nothing is smaller than [touch]. */
object Heights {
    val touch = 48.dp
    val field = 56.dp
    val secondary = 56.dp
    val button = 64.dp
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
