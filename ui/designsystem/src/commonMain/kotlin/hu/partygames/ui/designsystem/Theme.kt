package hu.partygames.ui.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Dark base with neon accents: readable under party lights without blinding anyone. */
private val PartyColors = darkColorScheme(
    primary = Color(0xFFFF4FA3),
    onPrimary = Color(0xFF28001A),
    primaryContainer = Color(0xFF6A1B4D),
    onPrimaryContainer = Color(0xFFFFD8EA),
    secondary = Color(0xFF38E8D0),
    onSecondary = Color(0xFF00201C),
    secondaryContainer = Color(0xFF10544C),
    onSecondaryContainer = Color(0xFFB9FFF2),
    tertiary = Color(0xFFFFD23F),
    background = Color(0xFF120E1C),
    onBackground = Color(0xFFF2EEFA),
    surface = Color(0xFF120E1C),
    onSurface = Color(0xFFF2EEFA),
    surfaceVariant = Color(0xFF272038),
    onSurfaceVariant = Color(0xFFC9C0DC),
    surfaceContainerHigh = Color(0xFF272038),
    outline = Color(0xFF6F6588),
)

@Composable
fun PartyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PartyColors,
        typography = PartyTypography,
        shapes = PartyShapes,
        content = content,
    )
}
