package hu.partygames.ui.designsystem

import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val Colors = darkColorScheme(
    primary = Palette.pink,
    onPrimary = Palette.ink,
    primaryContainer = Palette.surf3,
    onPrimaryContainer = Palette.tx,
    secondary = Palette.teal,
    onSecondary = Palette.ink,
    secondaryContainer = Palette.teal,
    onSecondaryContainer = Palette.ink,
    tertiary = Palette.yellow,
    onTertiary = Palette.ink,
    background = Palette.bg,
    onBackground = Palette.tx,
    surface = Palette.bg,
    onSurface = Palette.tx,
    surfaceVariant = Palette.surf2,
    onSurfaceVariant = Palette.tx2,
    surfaceContainerLowest = Palette.deep,
    surfaceContainerLow = Palette.surf,
    surfaceContainer = Palette.surf,
    surfaceContainerHigh = Palette.surf2,
    surfaceContainerHighest = Palette.surf3,
    outline = Palette.fieldLine,
    outlineVariant = Palette.line2,
    error = Palette.err,
    onError = Palette.ink,
    scrim = Palette.deep,
)

/** @param reducedMotion stops everything that repeats and turns transitions into plain changes. */
@Composable
fun PartyTheme(reducedMotion: Boolean = false, content: @Composable () -> Unit) {
    val type = partyType()
    CompositionLocalProvider(LocalPartyType provides type, LocalReducedMotion provides reducedMotion) {
        MaterialTheme(
            colorScheme = Colors,
            typography = type.material(),
            shapes = PartyShapes,
        ) {
            // Inside the Material theme, which would otherwise put its ripple here.
            CompositionLocalProvider(LocalIndication provides FocusRing, content = content)
        }
    }
}
