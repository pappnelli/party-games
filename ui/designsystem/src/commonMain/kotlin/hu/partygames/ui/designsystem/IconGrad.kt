package hu.partygames.ui.designsystem

import androidx.compose.ui.graphics.Color

/** The two ends of an icon's diagonal gradient. */
enum class IconGrad(internal val colors: List<Color>) {
    PINK(Accents.pink.colors),
    ORANGE(Accents.orange.colors),
    VIOLET(Accents.violet.colors),
    TEAL(Accents.teal.colors),
    YELLOW(Accents.yellow.colors),
    GREEN(Accents.green.colors),
    GOLD(Accents.gold.colors),
    PRISM(listOf(Palette.pink, Palette.violet, Palette.blue, Palette.teal)),
    LIGHT(listOf(Palette.tx, Color(0xFFFFE3D0))),
    INK(listOf(Palette.ink, Color(0xFF43102F))),
}

/** The gradient that goes with an accent. */
fun gradOf(accent: Accent): IconGrad = when (accent) {
    Accents.orange -> IconGrad.ORANGE
    Accents.violet -> IconGrad.VIOLET
    Accents.teal -> IconGrad.TEAL
    Accents.yellow -> IconGrad.YELLOW
    Accents.green -> IconGrad.GREEN
    Accents.gold -> IconGrad.GOLD
    else -> IconGrad.PINK
}
