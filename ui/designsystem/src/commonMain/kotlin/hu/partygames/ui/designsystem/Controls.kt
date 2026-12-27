package hu.partygames.ui.designsystem

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** A filter or a name to pick. A chosen one is turquoise unless [accent] says otherwise. */
@Composable
fun Chip(
    text: String,
    onClick: (() -> Unit)?,
    selected: Boolean = false,
    enabled: Boolean = true,
    error: Boolean = false,
    accent: Accent = Accents.teal,
    icon: String? = null,
) {
    val shape = Radii.pill
    val source = remember { MutableInteractionSource() }
    val color = when {
        error -> Palette.err
        !enabled -> Palette.tx3
        selected -> Palette.ink
        else -> Palette.tx
    }
    val look = if (selected && enabled) {
        Modifier.glow(accent.glow, shape).background(accent.brush, shape)
    } else {
        Modifier.background(Palette.shine.copy(alpha = 0.05f), shape)
            .border(1.dp, if (error) Palette.err else Palette.line2, shape)
    }
    // Without onClick it only shows something.
    val click = if (onClick == null) {
        Modifier
    } else {
        Modifier.pressable(source)
            .selectable(
                selected,
                source,
                indication = FocusRing,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
    }
    Row(
        click.then(look).heightIn(min = Heights.touch).padding(horizontal = Spacing.large),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) PartyIcon(icon, grad = if (selected) IconGrad.INK else gradOf(accent), size = 16.dp)
        val type = LocalPartyType.current
        Text(text, style = type.button.copy(fontSize = type.bodyM.fontSize), color = color)
    }
}

/** On is pink. The row that holds its label should be the thing that is toggled, where there is one. */
@Composable
fun PartySwitch(checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val still = LocalReducedMotion.current
    val at by animateDpAsState(
        if (checked) 30.dp else 4.dp,
        if (still) snap() else tween(Motion.TAP, easing = Motion.out),
        label = "switch",
    )
    val shape = Radii.pill
    val track = if (checked) {
        Modifier.glow(Palette.pink, shape, Glow.HINT).background(Accents.pink.brush, shape)
    } else {
        Modifier.background(Palette.surf3, shape).border(1.dp, Palette.line2, shape)
    }
    Box(
        Modifier.toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .size(width = 60.dp, height = Heights.touch),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.size(width = 60.dp, height = 34.dp).then(track))
        Box(Modifier.offset(x = at).size(26.dp).background(if (checked) Palette.shine else Palette.tx3, CircleShape))
    }
}

/** A few options of which one is chosen. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
        options.forEachIndexed { index, option ->
            val on = index == selected
            val shape = Radii.pill
            val look = if (on) {
                Modifier.glow(Palette.teal, shape).background(Accents.teal.brush, shape)
            } else {
                Modifier.background(Palette.shine.copy(alpha = 0.04f), shape).border(1.dp, Palette.line2, shape)
            }
            Box(
                Modifier.weight(1f).selectable(on, role = Role.RadioButton) { onSelect(index) }.then(look)
                    .heightIn(min = Heights.touch).padding(horizontal = Spacing.small),
                contentAlignment = Alignment.Center,
            ) {
                val style = LocalPartyType.current.label
                WholeWords(option, style.copy(color = if (on) Palette.ink else Palette.tx2))
            }
        }
    }
}

/**
 * A text field: turquoise ring when typing, red with a hint when wrong.
 *
 * @param placeholder shown while empty.
 */
@Composable
fun Field(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    hint: String? = null,
    error: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    actions: KeyboardActions = KeyboardActions.Default,
) {
    var focused by remember { mutableStateOf(false) }
    val type = LocalPartyType.current
    val shape = Radii.field
    val frame = when {
        error -> Palette.err
        focused -> Palette.teal
        else -> Palette.fieldLine
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        BasicTextField(
            value,
            onChange,
            Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
            enabled = enabled,
            singleLine = singleLine,
            keyboardOptions = keyboard,
            keyboardActions = actions,
            textStyle = type.bodyM.copy(color = if (enabled) Palette.tx else Palette.tx3),
            cursorBrush = SolidColor(Palette.teal),
            // The label belongs to the field: tapping it starts typing, and a screen reader reads it with it.
            decorationBox = { inner ->
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                    label?.let { Text(it.uppercase(), style = type.label, color = Palette.tx2) }
                    Box(
                        Modifier.fillMaxWidth()
                            .then(if (focused) Modifier.glow(Palette.teal, shape, Glow.HINT) else Modifier)
                            .background(Palette.fieldFill, shape)
                            .border(if (focused || error) 2.dp else 1.5.dp, frame, shape)
                            .heightIn(min = if (singleLine) Heights.field else 110.dp)
                            .padding(horizontal = Spacing.large, vertical = Spacing.medium),
                        contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
                    ) {
                        if (value.isEmpty()) placeholder?.let { Text(it, style = type.bodyM, color = Palette.tx3) }
                        inner()
                    }
                }
            },
        )
        hint?.let { Text(it, style = type.bodyM, color = if (error) Palette.err else Palette.tx3) }
    }
}

/** Something to look out for (yellow) or something that went wrong (red), always with an icon. */
@Composable
fun Notice(text: String, error: Boolean = false) {
    val shape = Radii.field
    val color = if (error) Palette.err else Palette.yellow
    Row(
        Modifier.fillMaxWidth().background(color.copy(alpha = 0.08f), shape)
            .border(1.dp, color.copy(alpha = 0.6f), shape).padding(horizontal = 14.dp, vertical = Spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PartyIcon("warning", grad = if (error) IconGrad.PINK else IconGrad.YELLOW, size = 20.dp)
        Text(text, style = LocalPartyType.current.bodyM, color = color)
    }
}

/** A stencil label stuck on askew. */
@Composable
fun Sticker(text: String, brush: Brush = Accents.yellow.brush) {
    val type = LocalPartyType.current
    Text(
        text.uppercase(),
        Modifier.graphicsLayer { rotationZ = -4f }.background(brush)
            .padding(horizontal = Spacing.large, vertical = Spacing.small),
        style = type.titleM.copy(fontFamily = type.fonts.punk, color = Palette.ink),
        textAlign = TextAlign.Center,
    )
}
