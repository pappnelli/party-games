package hu.partygames.ui.designsystem

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A small button or a word to pick; the chosen one is light. Without [onClick] it only tells. */
@Composable
fun Chip(
    text: String,
    onClick: (() -> Unit)?,
    selected: Boolean = false,
    enabled: Boolean = true,
    error: Boolean = false,
    icon: String? = null,
) {
    val source = remember { MutableInteractionSource() }
    val color = when {
        error -> Palette.err
        selected -> Palette.ink
        !enabled -> Palette.tx3
        else -> Palette.tx
    }
    val look = when {
        selected -> Modifier.chosen(Radii.pill)
        onClick == null -> Modifier.background(Palette.scrim, Radii.pill)
        else -> Modifier.ghost(Radii.pill, if (enabled) color else Palette.line)
    }
    val click = if (onClick == null) {
        Modifier
    } else {
        Modifier.pressable(source).selectable(
            selected,
            source,
            indication = FocusRing,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        )
    }
    Row(
        click.then(look).heightIn(min = Heights.chip).padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) PartyIcon(icon, grad = if (selected) IconGrad.INK else IconGrad.LIGHT, size = 18.dp)
        val weight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        Text(text, style = LocalPartyType.current.bodyM.copy(fontSize = 17.sp, fontWeight = weight), color = color)
    }
}

/** The row that holds its label should be the thing that is toggled, where there is one. */
@Composable
fun PartySwitch(checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val still = LocalReducedMotion.current
    val at by animateDpAsState(
        if (checked) 26.dp else 4.dp,
        if (still) snap() else tween(Motion.TAP, easing = Motion.out),
        label = "switch",
    )
    val light = sceneAccent.glow
    val track = if (checked) light.copy(alpha = 0.55f) else Palette.shine.copy(alpha = 0.14f)
    Box(
        Modifier.toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .size(width = 52.dp, height = Heights.touch),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier.size(width = 52.dp, height = 30.dp).background(track, Radii.pill)
                .border(1.dp, if (checked) Palette.line2 else Palette.line, Radii.pill),
        )
        val glow = if (checked) Modifier.glow(light, CircleShape) else Modifier
        Box(
            Modifier.offset(x = at).size(22.dp).then(glow)
                .background(if (checked) Palette.shine else Palette.tx3, CircleShape),
        )
    }
}

/**
 * A few options in one rounded bar, the chosen one light. They share the width,
 * and scroll sideways where they do not fit.
 */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val scroll = rememberScrollState()
    val places = remember(options) { mutableStateMapOf<Int, IntRange>() }
    val at = places[selected]
    LaunchedEffect(at) { if (at != null) scroll.scrollTo((at.first + at.last) / 2 - scroll.viewportSize / 2) }
    val track = Modifier.background(Palette.scrim, Radii.pill).border(1.dp, Palette.line2, Radii.pill)
    BoxWithConstraints(Modifier.fillMaxWidth().then(track).clip(Radii.pill)) {
        val wide = maxWidth
        Row(
            Modifier.horizontalScroll(scroll).widthIn(min = wide).padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            options.forEachIndexed { index, option ->
                Word(option, index == selected, { onSelect(index) }) { places[index] = it }
            }
        }
    }
}

@Composable
private fun Word(text: String, on: Boolean, onClick: () -> Unit, onPlace: (IntRange) -> Unit) {
    Box(
        Modifier.onPlaced {
            val from = it.positionInParent().x.toInt()
            onPlace(from..from + it.size.width)
        }.selectable(on, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = Heights.touch).padding(vertical = 4.dp)
            .then(if (on) Modifier.chosen(Radii.pill) else Modifier)
            .heightIn(min = Heights.touch - 8.dp).widthIn(min = Heights.touch).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        val style = LocalPartyType.current.bodyM.copy(
            fontSize = 17.sp,
            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
        )
        val color = if (on) Palette.ink else Palette.tx
        val shown = text.replaceFirstChar { it.uppercase() }
        Text(shown, style = style, color = color, maxLines = 1, softWrap = false)
    }
}

/** As many letters fit beside each other on a narrow phone; more go on two lines. */
private const val ONE_LINE = 36

/** A line that leads somewhere: its name, what is set there now, and an arrow. */
@Composable
fun LinkRow(title: String, onClick: () -> Unit, value: String = "", icon: String? = null) {
    val type = LocalPartyType.current
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth().pressable(source)
            .clickable(source, indication = FocusRing, role = Role.Button, onClick = onClick)
            .hairline().heightIn(min = 50.dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { PartyIcon(it, grad = IconGrad.LIGHT, size = 20.dp) }
        val name = type.bodyM.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium)
        if (title.length + value.length > ONE_LINE) {
            Column(Modifier.weight(1f).padding(vertical = Spacing.small)) {
                Text(title, style = name, color = Palette.tx)
                Text(value, style = type.bodyM, color = Palette.tx2)
            }
        } else {
            Text(title, style = name, color = Palette.tx)
            Text(
                value,
                Modifier.weight(1f).padding(vertical = Spacing.small),
                style = type.bodyM,
                color = Palette.tx2,
                textAlign = TextAlign.End,
            )
        }
        PartyIcon("caret-right", grad = IconGrad.LIGHT, size = 16.dp)
    }
}

/**
 * A text field: a line that lights up when typing, red with a hint when wrong.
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
    /** Where several longer answers stand under each other, each starts low and grows with its text. */
    low: Boolean = false,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    actions: KeyboardActions = KeyboardActions.Default,
) {
    var focused by remember { mutableStateOf(false) }
    val type = LocalPartyType.current
    val light = if (error) Palette.err else sceneAccent.glow
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        BasicTextField(
            value,
            onChange,
            Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
            enabled = enabled,
            singleLine = singleLine,
            keyboardOptions = keyboard,
            keyboardActions = actions,
            textStyle = type.bodyL.copy(color = if (enabled) Palette.tx else Palette.tx3),
            cursorBrush = SolidColor(Palette.shine),
            // The label belongs to the field: tapping it starts typing, and a screen reader reads it with it.
            decorationBox = { inner ->
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.tiny)) {
                    label?.let { Text(it, style = type.label.copy(fontSize = 15.sp), color = Palette.tx2) }
                    Box(
                        Modifier.fillMaxWidth()
                            .then(if (focused || error) Modifier.tube(light) else Modifier.hairline())
                            .heightIn(min = if (singleLine || low) Heights.touch else 96.dp)
                            .padding(horizontal = 2.dp, vertical = Spacing.medium),
                        contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
                    ) {
                        if (value.isEmpty()) placeholder?.let { Text(it, style = type.bodyL, color = Palette.tx3) }
                        inner()
                    }
                }
            },
        )
        hint?.let { Text(it, style = type.bodyM, color = if (error) Palette.err else Palette.tx3) }
    }
}

/** Something to look out for, or in red something that went wrong, always with an icon. */
@Composable
fun Notice(text: String, error: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().glass(Radii.field, if (error) Palette.err else Palette.gold)
            .padding(horizontal = 14.dp, vertical = Spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PartyIcon("warning", grad = IconGrad.LIGHT, size = 20.dp)
        Text(text, style = LocalPartyType.current.bodyM, color = Palette.tx)
    }
}
