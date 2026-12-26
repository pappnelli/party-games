package hu.partygames.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** Small spaced capitals that name the group below. */
@Composable
fun Caption(text: String, color: androidx.compose.ui.graphics.Color = Palette.tx3) {
    val style = LocalPartyType.current.label.copy(fontSize = 11.sp)
    Text(text.uppercase(), style = style, color = color)
}

/** A sentence of explanation. */
@Composable
fun BodyText(text: String, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) {
    val style = LocalPartyType.current.bodyM.copy(fontSize = 14.5.sp, lineHeight = 21.sp)
    Text(text, modifier, style = style, color = Palette.tx2, textAlign = align)
}

/** The heading of a part of a screen. */
@Composable
fun SectionTitle(text: String) {
    val style = LocalPartyType.current.titleM.copy(fontSize = 22.sp, lineHeight = 28.sp)
    WholeWords(text, style.copy(color = Palette.tx), Modifier.padding(top = Spacing.small), TextAlign.Start)
}

/** Chips that wrap onto as many lines as they need. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) { content() }
}

/** An icon on its own dark tile. */
@Composable
fun IconBox(icon: String, grad: IconGrad = IconGrad.TEAL, size: Dp = 46.dp) {
    val shape = RoundedCornerShape(size / 3.5f)
    Box(
        Modifier.size(size).background(Palette.bg.copy(alpha = 0.85f), shape).border(1.dp, Palette.line, shape),
        contentAlignment = Alignment.Center,
    ) {
        PartyIcon(icon, grad = grad, size = size / 2)
    }
}

/** Settings rows that belong together, in one frame. */
@Composable
fun SettingGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(Radii.medium).background(Gradients.panel).border(1.dp, Palette.line, Radii.medium),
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
        IconBox(icon, grad, size = 40.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = type.titleM.copy(fontSize = 16.sp, lineHeight = 20.sp), color = Palette.tx)
            note?.let { Text(it, style = type.bodyM.copy(fontSize = 13.sp, lineHeight = 17.sp), color = Palette.tx3) }
        }
        trailing()
    }
}

/** A card with a name, what it means, and a switch; tapping anywhere flips it. */
@Composable
fun ToggleCard(title: String, checked: Boolean, onChange: (Boolean) -> Unit, note: String? = null) {
    val type = LocalPartyType.current
    SectionCard(onClick = { onChange(!checked) }) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = type.titleM.copy(fontSize = 17.sp, lineHeight = 22.sp), color = Palette.tx)
                note?.let { Text(it, style = type.bodyM.copy(fontSize = 13.5.sp), color = Palette.tx2) }
            }
            PartySwitch(checked, onChange)
        }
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
        Box(
            Modifier.size(150.dp).background(accent.from.copy(alpha = 0.1f), CircleShape)
                .border(2.dp, accent.from.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            PartyIcon(icon, grad = gradOf(accent), size = 60.dp)
        }
        WholeWords(title, type.displayM.copy(color = Palette.tx))
        BodyText(body, align = TextAlign.Center)
    }
}

/** A word in one of the accent faces, lit from inside: for a moment worth celebrating. */
@Composable
fun NeonWord(text: String, color: androidx.compose.ui.graphics.Color = Palette.violet, size: Int = 52) {
    val type = LocalPartyType.current
    val style = TextStyle(
        fontFamily = type.fonts.neon,
        fontSize = size.sp,
        lineHeight = (size * 1.1f).sp,
        letterSpacing = 0.08f.em,
        color = Palette.shine,
        shadow = if (Performance.lowPower) null else androidx.compose.ui.graphics.Shadow(color, blurRadius = 36f),
    )
    WholeWords(text.uppercase(), style)
}
