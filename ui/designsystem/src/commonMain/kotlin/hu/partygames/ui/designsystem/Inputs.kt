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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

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
    val look = if (selected) {
        Modifier.glow(Palette.teal, shape).background(Accents.teal.brush, shape)
    } else {
        Modifier.background(Palette.violet.copy(alpha = 0.06f), shape)
            .border(1.5.dp, Palette.violet.copy(alpha = 0.55f), shape)
    }
    val color = if (selected) {
        Palette.ink
    } else if (enabled) {
        Palette.tx
    } else {
        Palette.tx3
    }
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
            .then(look).heightIn(min = 60.dp).padding(horizontal = Spacing.large, vertical = Spacing.small),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) PartyIcon("check", grad = IconGrad.INK, size = 20.dp)
        Text(text, Modifier.weight(1f), style = type.button.copy(fontSize = 16.sp), color = color)
        note?.let { Text(it.uppercase(), style = type.label.copy(fontSize = 11.sp), color = color) }
    }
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
                        .background(accent.brush, shape)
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
            Modifier.size(58.dp).background(Palette.deep, CircleShape).border(2.dp, Palette.tx, CircleShape),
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

/** A 48 dp square button with only an icon. */
@Composable
fun RoundIconButton(
    icon: String,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    grad: IconGrad = IconGrad.TEAL,
) {
    val shape = Radii.field
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier.size(Heights.touch).pressable(source).background(Palette.shine.copy(alpha = 0.04f), shape)
            .border(1.dp, Palette.line2, shape)
            .clickable(
                source,
                indication = FocusRing,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        PartyIcon(icon, grad = if (enabled) grad else IconGrad.LIGHT, size = 22.dp, description = description)
    }
}

/**
 * A name and its points; the leader is gold.
 *
 * @param note a second, quieter line under the name.
 */
@Composable
fun ScoreRow(place: Int, name: String, points: String, leader: Boolean = place == 1, note: String? = null) {
    val type = LocalPartyType.current
    SectionCard(accent = if (leader) Palette.gold else null) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val badge = if (leader) {
                Modifier.glow(Palette.gold, CircleShape, Glow.HINT).background(Accents.gold.brush, CircleShape)
            } else {
                Modifier.background(Palette.shine.copy(alpha = 0.08f), CircleShape)
                    .border(1.dp, Palette.line2, CircleShape)
            }
            Box(Modifier.size(44.dp).then(badge), contentAlignment = Alignment.Center) {
                val ink = if (leader) Palette.ink else Palette.tx
                Text("$place", style = type.displayM.copy(fontSize = 18.sp), color = ink)
            }
            Column(Modifier.weight(1f)) {
                WholeWords(name, type.titleM.copy(fontSize = 20.sp, color = Palette.tx), align = TextAlign.Start)
                note?.let { Text(it, style = type.bodyM.copy(fontSize = 13.5.sp), color = Palette.tx2) }
            }
            if (points.isNotEmpty()) {
                Text(points, style = type.displayM.copy(fontSize = 26.sp), color = Palette.yellow)
                PartyIcon("star", grad = IconGrad.GOLD, size = 20.dp)
            }
        }
    }
}

/**
 * A panel over a darkened screen: an icon, a question, what it means, and the answers.
 *
 * @param accent the colour of its frame and light.
 * @param sticker a stencil label stuck on its corner.
 */
@Composable
fun PartyDialog(
    onDismiss: () -> Unit,
    accent: Color = Palette.pink,
    icon: String? = null,
    title: String? = null,
    body: String? = null,
    sticker: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val type = LocalPartyType.current
    Dialog(onDismissRequest = onDismiss) {
        Box(Modifier.padding(Spacing.screen)) {
            Column(
                Modifier.fillMaxWidth().glow(accent, Radii.large, Glow.HINT).background(Palette.surf2, Radii.large)
                    .border(1.dp, accent.copy(alpha = 0.5f), Radii.large).verticalScroll(rememberScrollState())
                    .padding(Spacing.section),
                verticalArrangement = Arrangement.spacedBy(Spacing.medium),
            ) {
                icon?.let { IconBox(it, grad = gradOf(accentOf(accent)), size = 60.dp) }
                title?.let { Text(it, style = type.displayM.copy(fontSize = 26.sp), color = Palette.tx) }
                body?.let { Text(it, style = type.bodyM.copy(fontSize = 15.sp), color = Palette.tx2) }
                content()
            }
            sticker?.let {
                Box(Modifier.align(Alignment.TopEnd).padding(end = 22.dp)) { Sticker(it, Accents.pink.brush) }
            }
        }
    }
}
