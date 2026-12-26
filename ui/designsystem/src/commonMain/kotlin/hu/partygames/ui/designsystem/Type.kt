package hu.partygames.ui.designsystem

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import hu.partygames.ui.designsystem.res.Res
import hu.partygames.ui.designsystem.res.bricolage
import hu.partygames.ui.designsystem.res.chakra_bold
import hu.partygames.ui.designsystem.res.chakra_medium
import hu.partygames.ui.designsystem.res.chakra_semibold
import hu.partygames.ui.designsystem.res.cormorant_italic
import hu.partygames.ui.designsystem.res.sedgwick
import hu.partygames.ui.designsystem.res.shoulders_inline
import hu.partygames.ui.designsystem.res.shoulders_stencil
import hu.partygames.ui.designsystem.res.unbounded
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.FontResource

/**
 * The seven families. The accent faces ([neon], [punk], [graffiti], [elegant]) show at most once a screen
 * and never in the text of a game being played.
 */
@Immutable
data class PartyFonts(
    val display: FontFamily,
    val body: FontFamily,
    val hud: FontFamily,
    val neon: FontFamily,
    val punk: FontFamily,
    val graffiti: FontFamily,
    val elegant: FontFamily,
)

/** The size scale of a phone; a television multiplies the density instead. */
@Immutable
data class PartyType(
    val fonts: PartyFonts,
    val displayXl: TextStyle,
    val displayL: TextStyle,
    val displayM: TextStyle,
    val titleL: TextStyle,
    val titleM: TextStyle,
    val bodyL: TextStyle,
    val bodyM: TextStyle,
    val label: TextStyle,
    val numberL: TextStyle,
    val numberXl: TextStyle,
    val button: TextStyle,
    val subtitle: TextStyle,
)

val LocalPartyType = staticCompositionLocalOf<PartyType> { error("PartyTheme is missing") }

@Composable
private fun variable(resource: FontResource, vararg weights: Int, style: FontStyle = FontStyle.Normal) = FontFamily(
    weights.map {
        Font(
            resource = resource,
            weight = FontWeight(it),
            style = style,
            variationSettings = FontVariation.Settings(FontVariation.weight(it)),
        )
    },
)

@Composable
private fun partyFonts() = PartyFonts(
    display = variable(Res.font.unbounded, 600, 800, 900),
    body = variable(Res.font.bricolage, 400, 500, 600, 700, 800),
    hud = FontFamily(
        Font(Res.font.chakra_medium, FontWeight.Medium),
        Font(Res.font.chakra_semibold, FontWeight.SemiBold),
        Font(Res.font.chakra_bold, FontWeight.Bold),
    ),
    neon = variable(Res.font.shoulders_inline, 800),
    punk = variable(Res.font.shoulders_stencil, 900),
    graffiti = FontFamily(Font(Res.font.sedgwick)),
    elegant = variable(Res.font.cormorant_italic, 300, 500, style = FontStyle.Italic),
)

@Composable
internal fun partyType(): PartyType {
    val fonts = partyFonts()
    fun display(size: Int, line: Int, weight: FontWeight) = TextStyle(
        fontFamily = fonts.display,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = (-0.02f).em,
    )

    fun body(size: Int, line: Int, weight: FontWeight) =
        TextStyle(fontFamily = fonts.body, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

    fun hud(size: Int, line: Int) =
        TextStyle(fontFamily = fonts.hud, fontWeight = FontWeight.Bold, fontSize = size.sp, lineHeight = line.sp)
    return PartyType(
        fonts = fonts,
        displayXl = display(72, 76, FontWeight.Black),
        displayL = display(46, 52, FontWeight.Black),
        displayM = display(28, 34, FontWeight.ExtraBold),
        titleL = body(26, 32, FontWeight.ExtraBold),
        titleM = body(19, 24, FontWeight.ExtraBold),
        bodyL = body(20, 28, FontWeight.Medium),
        bodyM = body(16, 23, FontWeight.Normal),
        label = hud(13, 16).copy(letterSpacing = 0.16f.em),
        numberL = hud(42, 44),
        numberXl = hud(96, 96),
        button = body(18, 22, FontWeight.ExtraBold),
        subtitle = TextStyle(
            fontFamily = fonts.elegant,
            fontWeight = FontWeight.Light,
            fontStyle = FontStyle.Italic,
            fontSize = 20.sp,
            lineHeight = 24.sp,
        ),
    )
}

/** The same scale for the Material parts that are still in use. */
internal fun PartyType.material() = Typography(
    displayLarge = displayXl,
    displayMedium = displayL,
    displaySmall = displayM,
    headlineLarge = displayM,
    headlineMedium = titleL,
    headlineSmall = titleL,
    titleLarge = titleM.copy(fontSize = 21.sp, lineHeight = 26.sp),
    titleMedium = titleM.copy(fontSize = 17.sp, lineHeight = 22.sp),
    titleSmall = bodyM.copy(fontWeight = FontWeight.Bold),
    bodyLarge = bodyM,
    bodyMedium = bodyM.copy(fontSize = 14.5.sp, lineHeight = 21.sp),
    bodySmall = bodyM.copy(fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = button.copy(fontSize = 15.sp, lineHeight = 20.sp),
    labelMedium = label,
    labelSmall = label.copy(fontSize = 11.sp, lineHeight = 14.sp),
)
