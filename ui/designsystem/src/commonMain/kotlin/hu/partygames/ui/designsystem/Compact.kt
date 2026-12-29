package hu.partygames.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A button that shares its line with what it acts on, such as the field it sends. */
@Composable
fun SideButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    val shape = Radii.field
    val source = remember { MutableInteractionSource() }
    val fill = if (enabled) Modifier.sky(sceneAccent, shape) else Modifier.glass(shape)
    Box(
        Modifier.pressable(source).then(fill).clip(shape)
            .clickable(source, indication = FocusRing, enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = Heights.touch).padding(horizontal = Spacing.large),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = LocalPartyType.current.button, color = if (enabled) Palette.ink else Palette.tx3)
    }
}

/** A person as a light: a disc in their own colour with their initial, lit or waiting. */
@Composable
fun Orb(name: String, light: Color, lit: Boolean = true, size: Dp = 42.dp) {
    val fill = if (lit) {
        Modifier.glow(light, CircleShape, Glow.HINT).background(light, CircleShape)
            .background(SpotLight(Color(0xE6FFF1CF), x = 0.5f, y = 0.6f, reach = 0.5f), CircleShape)
    } else {
        Modifier.background(Color(0xC71E0A20), CircleShape).background(light.copy(alpha = 0.36f), CircleShape)
            .border(1.5.dp, light.copy(alpha = 0.85f), CircleShape)
    }
    Box(Modifier.size(size).then(fill).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        // The disc is a drawing of a fixed size.
        FixedLetters {
            Text(
                name.trim().take(1).uppercase(),
                style = LocalPartyType.current.titleM.copy(fontSize = (size.value * LETTER).sp),
                color = if (lit) Palette.ink else Palette.tx,
            )
        }
    }
}

private const val LETTER = 0.4f

/** The light ring around somebody who is chosen. */
private fun Modifier.ring() = drawBehind {
    drawCircle(Palette.shine, size.minDimension / 2 + 3.dp.toPx(), style = Stroke(3.dp.toPx()))
}

/** A person's light with the name under it, to tap; without [onClick] it only shows who is meant. */
@Composable
fun PersonLight(
    name: String,
    light: Color,
    lit: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 60.dp,
    onClick: (() -> Unit)? = null,
) {
    val source = remember { MutableInteractionSource() }
    val click = if (onClick == null) {
        Modifier
    } else {
        Modifier.pressable(source)
            .selectable(lit, source, indication = FocusRing, role = Role.Button, onClick = onClick)
    }
    Column(
        modifier.then(click).padding(vertical = Spacing.tiny),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(if (lit && onClick != null) Modifier.ring() else Modifier) { Orb(name, light, lit, size) }
        val style = LocalPartyType.current.bodyM.copy(
            fontWeight = if (lit) FontWeight.SemiBold else FontWeight.Normal,
            color = if (lit) Palette.tx else Palette.tx2,
        )
        WholeWords(name, style, Modifier.fillMaxWidth(), lines = 1)
    }
}
