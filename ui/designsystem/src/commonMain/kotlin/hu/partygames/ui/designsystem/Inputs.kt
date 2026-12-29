package hu.partygames.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** A vote for one player or answer. */
@Composable
fun VoteButton(
    text: String,
    onClick: () -> Unit,
    selected: Boolean = false,
    enabled: Boolean = true,
    note: String? = null,
) {
    val type = LocalPartyType.current
    val shape = Radii.field
    val light = sceneAccent.glow
    val look = if (selected) Modifier.glass(shape, light).clip(shape).litSide(light) else Modifier.glass(shape)
    val color = if (enabled || selected) Palette.tx else Palette.tx3
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth().pressable(source)
            .selectable(
                selected,
                source,
                indication = FocusRing,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .then(look).heightIn(min = 56.dp).padding(horizontal = Spacing.large, vertical = Spacing.small),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) PartyIcon("check", grad = IconGrad.LIGHT, size = 20.dp)
        Text(
            text,
            Modifier.weight(1f),
            style = type.bodyL.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
            color = color,
        )
        note?.let { Text(it, style = type.label, color = color) }
    }
}

/** The upright neon tube at the left edge of a chosen answer. */
private fun Modifier.litSide(light: Color) = drawBehind {
    val wide = size.width
    drawRect(Brush.horizontalGradient(listOf(light.copy(alpha = 0.6f), light.copy(alpha = 0.05f)), 0f, wide))
    val high = size.height - 20.dp.toPx()
    drawRoundRect(Palette.shine, Offset(6.dp.toPx(), 10.dp.toPx()), Size(4.dp.toPx(), high), CornerRadius(2.dp.toPx()))
}

/** Keeps the words from under the "VS" between the two sides. */
private val CLEAR_OF_VS = 26.dp
private const val STACKED_FROM = 1.3f

/** Either this or that, with the VS badge between. */
@Composable
fun VersusPicker(first: String, second: String, onPick: (Int) -> Unit, selected: Int? = null) {
    val type = LocalPartyType.current
    // Large letters need the whole width: the two sides then stand under each other.
    val stacked = LocalDensity.current.fontScale > STACKED_FROM
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val sides = @Composable { side: Modifier ->
            listOf(first to Accents.teal, second to Accents.pink).forEachIndexed { index, (text, accent) ->
                val shape = Radii.large
                val source = remember { MutableInteractionSource() }
                val strength = if (selected == index) Glow.SPOTLIGHT else Glow.LIT
                Box(
                    side.pressable(source).glow(accent.glow, shape, strength)
                        .sky(accent, shape)
                        .selectable(
                            selected == index,
                            source,
                            indication = FocusRing,
                            role = Role.Button,
                        ) {
                            onPick(index)
                        }
                        .heightIn(min = if (stacked) 120.dp else 190.dp)
                        .padding(horizontal = CLEAR_OF_VS, vertical = CLEAR_OF_VS),
                    contentAlignment = Alignment.Center,
                ) {
                    WholeWords(text, type.titleM.copy(fontSize = 20.sp, color = Palette.ink))
                    if (selected == index) {
                        PartyIcon("check-circle", Modifier.align(Alignment.BottomCenter), IconGrad.INK)
                    }
                }
            }
        }
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) { sides(Modifier.fillMaxWidth()) }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) { sides(Modifier.weight(1f)) }
        }
        Box(
            Modifier.size(58.dp).background(Palette.surf, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            // The circle is a drawing of a fixed size.
            FixedLetters { Text("VS", style = type.displayM.copy(fontSize = 20.sp), color = Palette.tx) }
        }
    }
}

/** A number with a minus and a plus. */
@Composable
fun Stepper(value: Int, onChange: (Int) -> Unit, range: IntRange, fewer: String, more: String) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.screen, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundIconButton("minus", fewer, { onChange(value - 1) }, enabled = value > range.first)
        Text("$value", style = LocalPartyType.current.numberL, color = Palette.tx, textAlign = TextAlign.Center)
        RoundIconButton("plus", more, { onChange(value + 1) }, enabled = value < range.last)
    }
}

/** A round button of glass with only an icon. */
@Composable
fun RoundIconButton(icon: String, description: String, onClick: () -> Unit, enabled: Boolean = true) {
    val shape = CircleShape
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier.size(Heights.touch).pressable(source).glass(shape)
            .clickable(
                source,
                indication = FocusRing,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val shown = Modifier.alpha(if (enabled) 1f else FAINT)
        PartyIcon(icon, shown, IconGrad.LIGHT, size = 22.dp, description = description)
    }
}

/**
 * A name and its points on one line of a panel; the leader's light is on.
 *
 * @param light the player's own colour.
 * @param note a second, quieter line under the name.
 */
@Composable
fun ScoreRow(
    place: Int,
    name: String,
    points: String,
    light: Color,
    leader: Boolean = place == 1,
    note: String? = null,
) {
    val type = LocalPartyType.current
    Row(
        Modifier.fillMaxWidth().drawBehind {
            if (place >
                1
            ) {
                drawLine(Palette.line, Offset.Zero, Offset(size.width, 0f))
            }
        }
            .heightIn(min = 58.dp).padding(horizontal = Spacing.large, vertical = Spacing.small),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$place", Modifier.widthIn(min = 16.dp), style = type.bodyM, color = Palette.tx2)
        Orb(name, light, leader, 40.dp)
        Column(Modifier.weight(1f)) {
            val weight = if (leader) FontWeight.SemiBold else FontWeight.Medium
            WholeWords(name, type.titleM.copy(fontWeight = weight, color = Palette.tx), align = TextAlign.Start)
            note?.let { Text(it, style = type.label.copy(fontWeight = FontWeight.Normal), color = Palette.tx2) }
        }
        if (points.isNotEmpty()) Text(points, style = type.titleM.copy(fontSize = 22.sp), color = Palette.tx)
    }
}

/** A sheet that rises from the bottom over a darkened screen: a question, what it means, and the answers. */
@Composable
fun PartyDialog(
    onDismiss: () -> Unit,
    title: String? = null,
    body: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val type = LocalPartyType.current
    val light = sceneAccent.glow
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val outside = remember { MutableInteractionSource() }
        Box(
            // Tapping beside the sheet closes it; a screen reader closes it with "back".
            Modifier.fillMaxSize().clickable(outside, indication = null, onClick = onDismiss)
                .clearAndSetSemantics {}.safeDrawingPadding(),
        )
        Column(Modifier.fillMaxSize().statusBarsPadding(), Arrangement.Bottom, Alignment.CenterHorizontally) {
            val tint = listOf(light.copy(alpha = 0.34f), light.copy(alpha = 0.1f))
            Column(
                Modifier.widthIn(max = 600.dp).fillMaxWidth().glow(light, Radii.sheet, Glow.HINT)
                    .background(Palette.surf, Radii.sheet).background(Brush.verticalGradient(tint), Radii.sheet)
                    .clip(Radii.sheet).verticalScroll(rememberScrollState()).navigationBarsPadding()
                    .padding(
                        start = Spacing.screen,
                        end = Spacing.screen,
                        top = Spacing.section,
                        bottom = Spacing.large,
                    ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                title?.let {
                    val style = type.displayM.copy(fontSize = 34.sp, lineHeight = 38.sp, color = Palette.tx)
                    WholeWords(it, style, align = TextAlign.Start)
                }
                body?.let { BodyText(it) }
                content()
            }
        }
    }
}

private const val FAINT = 0.4f
