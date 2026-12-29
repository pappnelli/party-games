package hu.partygames.ui.designsystem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Quiet words that name the group below. */
@Composable
fun Caption(text: String, color: Color = Palette.tx2) {
    val shown = text.replaceFirstChar { it.uppercase() }
    Text(shown, style = LocalPartyType.current.label.copy(fontSize = 15.sp), color = color)
}

/** A sentence of explanation. */
@Composable
fun BodyText(text: String, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) {
    val style = LocalPartyType.current.bodyM.copy(fontSize = 17.sp, lineHeight = 23.sp)
    Text(text, modifier, style = style, color = Palette.tx, textAlign = align)
}

/** The heading of a part of a screen. */
@Composable
fun SectionTitle(text: String) {
    val style = LocalPartyType.current.titleM.copy(fontSize = 21.sp, lineHeight = 26.sp)
    WholeWords(text, style.copy(color = Palette.tx), Modifier.padding(top = Spacing.small), TextAlign.Start)
}

/** Chips that wrap onto as many lines as they need. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(
        // The lines under the words join into one.
        horizontalArrangement = Arrangement.Start,
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) { content() }
}

/** An icon on its own dark tile. */
@Composable
fun IconBox(icon: String, grad: IconGrad = IconGrad.TEAL, size: Dp = 46.dp) {
    val shape = RoundedCornerShape(size / 3.5f)
    Box(
        Modifier.size(size).glass(shape),
        contentAlignment = Alignment.Center,
    ) {
        PartyIcon(icon, grad = grad, size = size / 2)
    }
}

/** Settings rows that belong together, in one frame. */
@Composable
fun SettingGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().glass(Radii.medium).clip(Radii.medium),
        content = content,
    )
}

/**
 * One setting: an icon, its name, what it does, and at the right its value or switch.
 *
 * @param onClick the whole row answers to the finger.
 */
@Composable
fun SettingRow(
    icon: String,
    title: String,
    note: String? = null,
    grad: IconGrad = IconGrad.TEAL,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = { PartyIcon("caret-right", size = 16.dp) },
) {
    val type = LocalPartyType.current
    val click = if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick)
    Row(
        Modifier.fillMaxWidth().then(click).drawBehind { drawLine(Palette.line, Offset.Zero, Offset(size.width, 0f)) }
            .heightIn(min = 60.dp).padding(horizontal = Spacing.large, vertical = Spacing.small),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PartyIcon(icon, grad = grad, size = 24.dp)
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = type.titleM.copy(fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium),
                color = Palette.tx,
            )
            note?.let { Text(it, style = type.bodyM.copy(fontSize = 14.sp, lineHeight = 18.sp), color = Palette.tx2) }
        }
        trailing()
    }
}

/** A name, what it means, and a switch; tapping anywhere on the line flips it. */
@Composable
fun ToggleCard(title: String, checked: Boolean, onChange: (Boolean) -> Unit, note: String? = null) {
    val type = LocalPartyType.current
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button) { onChange(!checked) }.hairline()
            .heightIn(min = 52.dp).padding(vertical = Spacing.tiny),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            val weight = if (checked) FontWeight.SemiBold else FontWeight.Medium
            Text(title, style = type.bodyM.copy(fontSize = 17.sp, fontWeight = weight), color = Palette.tx)
            note?.let { Text(it, style = type.bodyM.copy(fontSize = 15.sp, lineHeight = 19.sp), color = Palette.tx2) }
        }
        PartySwitch(checked, onChange)
    }
}

/** Nothing here yet, or not enough: a big ringed icon, what is missing, and what to do about it. */
@Composable
fun EmptyState(icon: String, title: String, body: String, accent: Accent = Accents.pink) {
    val type = LocalPartyType.current
    Column(
        Modifier.fillMaxWidth().padding(vertical = Spacing.block),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PartyIcon(icon, grad = gradOf(accent), size = 84.dp, glow = true)
        WholeWords(title, type.displayM.copy(color = Palette.tx))
        BodyText(body, align = TextAlign.Center)
    }
}

/** A word lit from behind: for a moment worth celebrating. */
@Composable
fun NeonWord(text: String, color: Color = Palette.pink, size: Int = 72) {
    BigTitle(text, size, color, TextAlign.Center)
}
