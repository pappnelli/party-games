package hu.partygames.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em

private const val SHEEN_MILLIS = 3600

/** The jelly highlight on the upper half of a neon fill. */
internal fun Modifier.jelly(corner: Int): Modifier = drawWithContent {
    val inset = 3.dp.toPx()
    drawRoundRect(
        Brush.verticalGradient(
            listOf(Palette.shine.copy(alpha = 0.45f), Palette.shine.copy(alpha = 0f)),
            endY = size.height * HIGHLIGHT,
        ),
        topLeft = Offset(inset, inset),
        size = Size(size.width - 2 * inset, size.height * HIGHLIGHT),
        cornerRadius = CornerRadius((corner - 3).dp.toPx()),
    )
    drawContent()
}

private const val HIGHLIGHT = 0.45f

/** A band of light that crosses the main button now and then. */
@Composable
private fun Modifier.sheen(): Modifier {
    if (LocalReducedMotion.current) return this
    val run = rememberLoop(SHEEN_MILLIS)
    return drawWithContent {
        drawContent()
        val band = size.width / 4
        val x = run.value * (size.width + band) * 2 - band
        if (x < size.width + band) {
            val clear = Palette.shine.copy(alpha = 0f)
            drawRect(
                Brush.linearGradient(
                    listOf(clear, Palette.shine.copy(alpha = 0.35f), clear),
                    start = Offset(x - band, 0f),
                    end = Offset(x, size.height / 2),
                ),
            )
        }
    }
}

/**
 * The main action: a neon jelly button with a coin holding its icon.
 *
 * @param error the action failed or cannot be done for a reason that has to be said.
 */
@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    accent: Accent = Accents.pink,
    icon: String = "arrow-right",
    error: Boolean = false,
) {
    val shape = Radii.medium
    val source = remember { MutableInteractionSource() }
    val ink = when {
        error -> Palette.err
        !enabled -> Palette.tx3
        else -> Palette.ink
    }
    val fill = when {
        error -> Modifier.glow(Palette.err, shape, Glow.HINT).background(Palette.surf, shape)
            .border(2.dp, Palette.err, shape)

        !enabled -> Modifier.background(Palette.surf3, shape)

        else -> Modifier.glow(accent.glow, shape).background(accent.brush, shape).jelly(CORNER)
    }
    Box(
        Modifier.fillMaxWidth().pressable(source).then(fill).clip(shape)
            .then(if (enabled && !error) Modifier.sheen() else Modifier)
            .clickable(
                source,
                indication = FocusRing,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .heightIn(min = Heights.button),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.align(Alignment.CenterStart).padding(start = 9.dp).size(40.dp)
                .background(if (enabled && !error) Palette.ink else Palette.surf2, RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center,
        ) {
            PartyIcon(if (error) "warning" else icon, grad = if (enabled) gradOf(accent) else IconGrad.LIGHT)
        }
        Box(Modifier.padding(start = 56.dp, end = 56.dp, top = 10.dp, bottom = 10.dp)) {
            WholeWords(text, LocalPartyType.current.button.copy(color = ink))
        }
    }
}

/** A quieter action: dark, with a gradient frame. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    accent: Accent = Accents.teal,
    icon: String? = null,
) {
    val shape = Radii.medium
    val source = remember { MutableInteractionSource() }
    val frame = if (enabled) {
        Modifier.glow(accent.glow, shape, Glow.HINT).background(Palette.surf, shape).border(2.dp, accent.brush, shape)
    } else {
        Modifier.background(Palette.surf3, shape)
    }
    Box(
        Modifier.fillMaxWidth().pressable(source).then(frame).clip(shape)
            .clickable(
                source,
                indication = FocusRing,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .heightIn(min = Heights.secondary),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            PartyIcon(icon, Modifier.align(Alignment.CenterStart).padding(start = Spacing.large), gradOf(accent))
        }
        val side = if (icon == null) Spacing.large else 48.dp
        Box(Modifier.padding(horizontal = side, vertical = Spacing.small)) {
            val color = if (enabled) Palette.tx else Palette.tx3
            WholeWords(text, LocalPartyType.current.button.copy(color = color))
        }
    }
}

/** Underlined capitals for the least important actions; still 48 dp to the finger. */
@Composable
fun TextLink(
    text: String,
    onClick: () -> Unit,
    color: Color = Palette.teal,
    icon: String? = null,
    enabled: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    val shown = if (enabled) color else Palette.tx3
    Box(
        Modifier.pressable(source)
            .clickable(
                source,
                indication = FocusRing,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .heightIn(min = Heights.touch).padding(horizontal = Spacing.tiny),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                PartyIcon(icon, grad = if (enabled) gradOf(accentOf(color)) else IconGrad.LIGHT, size = 16.dp)
            }
            Text(
                text.uppercase(),
                style = LocalPartyType.current.label.copy(letterSpacing = 0.06f.em),
                color = shown,
                textDecoration = TextDecoration.Underline,
            )
        }
    }
}

/**
 * A panel of the list or the screen.
 *
 * @param accent frames it in a family colour.
 */
@Composable
fun SectionCard(accent: Color? = null, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = Radii.medium
    val source = remember { MutableInteractionSource() }
    val press = if (onClick == null) Modifier else Modifier.pressable(source)
    val light = if (accent == null) Modifier else Modifier.glow(accent, shape, Glow.HINT)
    val click = if (onClick == null) {
        Modifier
    } else {
        Modifier.clickable(source, indication = FocusRing, role = Role.Button, onClick = onClick)
    }
    Column(
        Modifier.fillMaxWidth().then(press).lifted(shape).then(light)
            .background(Gradients.panel, shape)
            .border(if (accent == null) 1.dp else 2.dp, accent ?: Palette.line, shape)
            .clip(shape).then(click).heightIn(min = Heights.touch).padding(Spacing.large),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
        content = content,
    )
}

private const val CORNER = 20
