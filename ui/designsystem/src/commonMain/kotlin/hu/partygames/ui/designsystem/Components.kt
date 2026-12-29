package hu.partygames.ui.designsystem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val SHEEN_MILLIS = 5200

/** A band of light that crosses the main button now and then. */
@Composable
private fun Modifier.sheen(): Modifier {
    if (LocalReducedMotion.current) return this
    val run = rememberLoop(SHEEN_MILLIS)
    return drawWithContent {
        val band = size.width / 4
        val x = run.value * (size.width + band) * 2 - band
        if (x < size.width + band) {
            val clear = Palette.shine.copy(alpha = 0f)
            drawRect(
                Brush.linearGradient(
                    listOf(clear, Palette.shine.copy(alpha = 0.3f), clear),
                    start = Offset(x - band, 0f),
                    end = Offset(x, size.height / 2),
                ),
            )
        }
        drawContent()
    }
}

/**
 * The main action: a slice of the evening sky behind the screen.
 *
 * @param error the action failed or cannot be done for a reason that has to be said.
 */
@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    icon: String? = null,
    error: Boolean = false,
) {
    val shape = Radii.medium
    val source = remember { MutableInteractionSource() }
    val light = sceneAccent
    val lit = enabled && !error
    val fill = when {
        error -> Modifier.glass(shape, Palette.err)
        !enabled -> Modifier.glass(shape)
        else -> Modifier.glow(light.glow, shape, Glow.LIT).sky(light, shape)
    }
    val ink = when {
        error -> Palette.err
        enabled -> Palette.ink
        else -> Palette.tx3
    }
    Box(
        Modifier.fillMaxWidth().pressable(source).then(fill).clip(shape)
            .then(if (lit) Modifier.sheen() else Modifier)
            .clickable(source, indication = FocusRing, enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = Heights.button).padding(horizontal = Spacing.medium, vertical = Spacing.small),
        contentAlignment = Alignment.Center,
    ) {
        Labelled(if (error) "warning" else icon, text, LocalPartyType.current.button.copy(color = ink), lit)
    }
}

/** An icon beside its words, both in the middle. */
@Composable
private fun Labelled(icon: String?, text: String, style: TextStyle, dark: Boolean) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { PartyIcon(it, grad = if (dark) IconGrad.INK else IconGrad.LIGHT, size = 22.dp) }
        WholeWords(text, style, Modifier.weight(1f, fill = false))
    }
}

/** A quieter action, of glass. */
@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, enabled: Boolean = true, icon: String? = null) {
    val shape = Radii.medium
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier.fillMaxWidth().pressable(source).ghost(shape).clip(shape)
            .clickable(source, indication = FocusRing, enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = Heights.secondary).padding(horizontal = Spacing.medium, vertical = Spacing.small),
        contentAlignment = Alignment.Center,
    ) {
        val style = LocalPartyType.current.button.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium)
        Labelled(icon, text, style.copy(color = if (enabled) Palette.tx else Palette.tx3), dark = false)
    }
}

/** The smallest button, for the least important actions; still 48 dp to the finger. */
@Composable
fun TextLink(
    text: String,
    onClick: () -> Unit,
    color: Color = Palette.tx,
    icon: String? = null,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier.pressable(source)
            .clickable(source, indication = FocusRing, enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = Heights.touch).padding(vertical = Spacing.tiny)
            .ghost(Radii.link, if (enabled) color else Palette.line)
            .heightIn(min = Heights.touch - Spacing.small).padding(horizontal = 14.dp, vertical = Spacing.tiny),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) PartyIcon(icon, grad = IconGrad.LIGHT, size = 20.dp)
        val style = LocalPartyType.current.bodyM.copy(fontWeight = FontWeight.Medium)
        Text(text, style = style, color = if (enabled) color else Palette.tx3)
    }
}

/**
 * A panel of the list or the screen.
 *
 * @param accent tints the glass.
 */
@Composable
fun SectionCard(accent: Color? = null, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = Radii.medium
    val source = remember { MutableInteractionSource() }
    val press = if (onClick == null) Modifier else Modifier.pressable(source)
    val click = if (onClick == null) {
        Modifier
    } else {
        Modifier.clickable(source, indication = FocusRing, role = Role.Button, onClick = onClick)
    }
    val tint = accent ?: Color.Transparent
    // One that can be tapped has the edge of a button.
    val look = if (onClick == null) Modifier.glass(shape, tint) else Modifier.ghost(shape, tint = tint)
    Column(
        Modifier.fillMaxWidth().then(press).then(look)
            .clip(shape).then(click).heightIn(min = Heights.touch).padding(Spacing.large),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
        content = content,
    )
}
