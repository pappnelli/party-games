package hu.partygames.ui.designsystem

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Shade = Brush.verticalGradient(0.3f to Color.Transparent, 0.94f to Color(0xD1170A18))

/** A game on the shelf: its own small picture, its name and a few words. */
@Composable
fun GameTile(title: String, note: String, picture: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = Radii.medium
    val type = LocalPartyType.current
    val source = remember { MutableInteractionSource() }
    Box(
        modifier.pressable(source).clip(shape).background(Palette.surf)
            .clickable(source, indication = FocusRing, role = Role.Button, onClick = onClick),
    ) {
        TilePicture(picture, Modifier.matchParentSize())
        Column(
            Modifier.fillMaxWidth().background(Shade).border(1.dp, Palette.line, shape).heightIn(min = 138.dp)
                .padding(start = 14.dp, end = Spacing.small, top = 44.dp, bottom = Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.Bottom),
        ) {
            val size = if (title.length > LONG_TITLE) 19.sp else 22.sp
            val name = type.displayM.copy(fontSize = size, lineHeight = size * TIGHT, color = Palette.tx)
            WholeWords(title, name, align = TextAlign.Start)
            Text(note, style = type.label.copy(fontWeight = FontWeight.Normal, lineHeight = 17.sp), color = Palette.tx)
        }
    }
}

private const val LONG_TITLE = 14
private const val TIGHT = 1.1f

/** The parts of the app along the very bottom, with a light over the one that is open. */
@Composable
fun TabBar(tabs: List<Pair<String, String>>, open: Int, onOpen: (Int) -> Unit) {
    val light = sceneAccent.glow
    Row(
        // Reaches under the system's own bar, however tall that is.
        Modifier.fillMaxWidth()
            .drawBehind { drawRect(Color(0xE6260E24), size = Size(size.width, size.height * 3)) },
    ) {
        tabs.forEachIndexed { index, (icon, name) ->
            val on = index == open
            val glow = Modifier.drawBehind { tube(light, 26.dp.toPx(), size.width - 26.dp.toPx(), 0f) }
            Column(
                Modifier.weight(1f).then(if (on) glow else Modifier)
                    .selectable(on, role = Role.Tab) { onOpen(index) }.heightIn(min = 64.dp)
                    .padding(vertical = Spacing.small),
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PartyIcon(icon, grad = IconGrad.LIGHT, size = 24.dp)
                val style = LocalPartyType.current.label.copy(
                    fontSize = 13.sp,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (on) Palette.tx else Palette.tx2,
                )
                WholeWords(name, style, lines = 1)
            }
        }
    }
}
