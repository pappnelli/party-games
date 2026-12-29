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
import hu.partygames.ui.designsystem.res.outfit
import hu.partygames.ui.designsystem.res.playfair_italic
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.FontResource

/** [display] is for titles, names and the word everybody watches; [body] for everything else. */
@Immutable
data class PartyFonts(val display: FontFamily, val body: FontFamily)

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
    display = variable(Res.font.playfair_italic, 800, style = FontStyle.Italic),
    body = variable(Res.font.outfit, 400, 500, 600),
)

@Composable
internal fun partyType(): PartyType {
    val fonts = partyFonts()
    fun display(size: Int, line: Int) = TextStyle(
        fontFamily = fonts.display,
        fontWeight = FontWeight.ExtraBold,
        fontStyle = FontStyle.Italic,
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = (-0.015f).em,
        // Figures as tall as capitals: the face's own ones hang below the line.
        fontFeatureSettings = "lnum",
    )

    fun body(size: Int, line: Int, weight: FontWeight) =
        TextStyle(fontFamily = fonts.body, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)
    return PartyType(
        fonts = fonts,
        displayXl = display(84, 90),
        displayL = display(56, 62),
        displayM = display(32, 37),
        titleL = body(26, 31, FontWeight.SemiBold),
        titleM = body(18, 23, FontWeight.SemiBold),
        bodyL = body(19, 26, FontWeight.Normal),
        bodyM = body(16, 22, FontWeight.Normal),
        label = body(14, 18, FontWeight.Medium),
        numberL = body(40, 44, FontWeight.SemiBold),
        numberXl = body(92, 96, FontWeight.SemiBold),
        button = body(18, 22, FontWeight.SemiBold),
        subtitle = body(16, 21, FontWeight.Normal),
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
