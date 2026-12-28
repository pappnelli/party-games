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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** Set on a screen everybody watches and nobody touches: what does not fit there shrinks, as none can scroll. */
val LocalBigScreen = staticCompositionLocalOf { false }

/** How wide a page may grow; a wide browser window allows more than a phone's column. */
val LocalContentWidth = staticCompositionLocalOf { 600.dp }

/** A television is wider than a phone, so more fits in a line. */
private val BIG_SCREEN_WIDTH = 720.dp

/** Measures the content as tall as it likes, then scales it down until the whole of it shows. */
private fun Modifier.shrinkToFit() = layout { measurable, constraints ->
    val content = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
    val scale = minOf(1f, constraints.maxHeight.toFloat() / content.height.coerceAtLeast(1))
    layout(constraints.maxWidth, constraints.maxHeight) {
        content.placeWithLayer(0, 0) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0.5f, 0f)
        }
    }
}

private fun DrawScope.haze(color: Color, alpha: Float, x: Float, y: Float, radius: Float) {
    val centre = Offset(x, y)
    drawCircle(
        Brush.radialGradient(listOf(color.copy(alpha = alpha), Color.Transparent), centre, radius),
        radius,
        centre,
    )
}

/** The night street behind every screen: coloured fog, a fine grid and dots. */
private fun Modifier.backdrop(night: Boolean) = background(Palette.bg).drawBehind {
    if (night) {
        // Dark and quiet, so nobody can read a choice off a lit face.
        haze(Palette.blue, 0.18f, size.width / 2, 0f, 420.dp.toPx())
        return@drawBehind
    }
    haze(Palette.violet, 0.3f, size.width * 0.92f, 0f, 380.dp.toPx())
    haze(Palette.pink, 0.2f, 0f, 90.dp.toPx(), 340.dp.toPx())
    haze(Palette.coral, 0.12f, size.width / 2, size.height, 420.dp.toPx())
    val grid = 40.dp.toPx()
    val line = Palette.tx.copy(alpha = 0.03f)
    var x = 0f
    while (x < size.width) {
        drawLine(line, Offset(x, 0f), Offset(x, size.height))
        x += grid
    }
    var y = 0f
    while (y < size.height) {
        drawLine(line, Offset(0f, y), Offset(size.width, y))
        y += grid
    }
    var dotY = grid / 2
    while (dotY < size.height) {
        var dotX = grid / 2
        while (dotX < size.width) {
            drawCircle(Palette.tx.copy(alpha = 0.18f), 1.dp.toPx(), Offset(dotX, dotY))
            dotX += grid * 2
        }
        dotY += grid * 2
    }
}

/** What stands at the top of a screen. */
data class Heading(
    val subtitle: String? = null,
    /** A huge faint graffiti word behind the title; decoration only. */
    val tag: String? = null,
    /** The chip at the right: a round counter, a room code, a name. */
    val code: String? = null,
    val onBack: (() -> Unit)? = null,
    val backLabel: String? = null,
    val backIcon: String = "caret-left",
    /** The thin status line under the title: a few short facts about this screen. */
    val hud: List<HudPart> = emptyList(),
    /** What stands at the right of the title, in place of the chip. */
    val trailing: (@Composable () -> Unit)? = null,
    /** A dimmed background for what happens with eyes closed. */
    val night: Boolean = false,
)

/** One fact of the status line; [color] makes it stand out. */
data class HudPart(val text: String, val color: Color = Palette.tx3)

/** Scrollable page with a header and actions pinned to the bottom (one-handed use). */
@Composable
fun PartyScreen(
    title: String,
    bottomBar: @Composable ColumnScope.() -> Unit = {},
    heading: Heading = Heading(),
    content: @Composable ColumnScope.() -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides Palette.tx) {
        Box(Modifier.fillMaxSize().backdrop(heading.night)) {
            heading.tag?.let { GraffitiTag(it, Modifier.align(Alignment.TopEnd)) }
            Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
                val big = LocalBigScreen.current
                val width = if (big) BIG_SCREEN_WIDTH else LocalContentWidth.current
                Column(Modifier.widthIn(max = width).fillMaxSize()) {
                    if (title.isNotEmpty()) Header(title, heading)
                    if (heading.hud.isNotEmpty()) HudLine(heading.hud)
                    Column(
                        Modifier.weight(1f).fillMaxWidth().then(
                            if (big) {
                                Modifier.clipToBounds().shrinkToFit()
                            } else {
                                Modifier.verticalScroll(rememberScrollState())
                            },
                        ).padding(start = Spacing.screen, end = Spacing.screen, top = 6.dp, bottom = Spacing.section),
                        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
                        content = content,
                    )
                    ActionBar(bottomBar)
                }
            }
        }
    }
}

@Composable
private fun GraffitiTag(text: String, modifier: Modifier) {
    val type = LocalPartyType.current
    Text(
        text,
        modifier.padding(top = 50.dp).clearAndSetSemantics {}.graphicsLayer { rotationZ = -10f },
        style = TextStyle(fontFamily = type.fonts.graffiti, fontSize = 130.sp),
        color = Palette.teal.copy(alpha = 0.08f),
        maxLines = 1,
        softWrap = false,
    )
}

private const val CROWDED = 1.3f

@Composable
private fun Header(title: String, heading: Heading) {
    val type = LocalPartyType.current
    Row(
        Modifier.fillMaxWidth().padding(start = Spacing.screen, end = Spacing.screen, top = 18.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // With large letters the chips would squeeze the title to a letter a line: they go under it.
        val below = LocalDensity.current.fontScale > CROWDED
        heading.onBack?.let { BackButton(it, heading.backLabel, heading.backIcon) }
        Column(Modifier.weight(1f)) {
            val oneLine = 1.takeUnless { below } ?: Int.MAX_VALUE
            WholeWords(title, type.displayM.copy(brush = Gradients.title), align = TextAlign.Start, lines = oneLine)
            heading.subtitle?.let { Text(it, style = type.subtitle, color = Palette.blush) }
            if (below) {
                heading.code?.let { CodeChip(it) }
                heading.trailing?.invoke()
            }
        }
        if (!below) {
            heading.code?.let { CodeChip(it) }
            heading.trailing?.invoke()
        }
    }
}

@Composable
private fun HudLine(parts: List<HudPart>) {
    val style = LocalPartyType.current.label.copy(fontSize = 11.sp, letterSpacing = 0.12f.em)
    Row(
        Modifier.fillMaxWidth().background(Palette.deep.copy(alpha = 0.35f)).drawBehind {
            drawLine(Palette.line, Offset.Zero, Offset(size.width, 0f))
            drawLine(Palette.line, Offset(0f, size.height), Offset(size.width, size.height))
        }.padding(horizontal = Spacing.screen, vertical = 6.dp).clipToBounds(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(7.dp).glow(Palette.green, CircleShape, Glow.HINT).background(Palette.green, CircleShape))
        parts.forEachIndexed { index, part ->
            if (index > 0) Text("·", style = style, color = Palette.tx3)
            Text(part.text.uppercase(), style = style, color = part.color, maxLines = 1)
        }
    }
}

@Composable
private fun BackButton(onBack: () -> Unit, label: String?, icon: String) {
    val shape = RoundedCornerShape(16.dp)
    val source = remember { MutableInteractionSource() }
    Box(
        Modifier.size(Heights.touch).pressable(source)
            .background(Palette.bg.copy(alpha = 0.75f), shape)
            .border(1.dp, Palette.line2, shape)
            .clickable(source, indication = FocusRing, role = Role.Button, onClick = onBack),
        contentAlignment = Alignment.Center,
    ) {
        PartyIcon(icon, grad = IconGrad.TEAL, size = 22.dp, description = label)
    }
}

/** The pinned actions under a neon line. */
@Composable
private fun ActionBar(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(
            Brush.verticalGradient(listOf(Palette.bg.copy(alpha = 0.55f), Palette.deep.copy(alpha = 0.96f))),
        ).drawBehind {
            val inset = Spacing.screen.toPx()
            val neon = Brush.horizontalGradient(
                listOf(Color.Transparent, Palette.pink, Palette.teal, Color.Transparent),
                startX = inset,
                endX = size.width - inset,
            )
            drawLine(neon, Offset(inset, 0f), Offset(size.width - inset, 0f), 1.5.dp.toPx())
        }.padding(horizontal = Spacing.screen, vertical = Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

/** The dotted-off little tag at the top right: it only shows something. */
@Composable
private fun CodeChip(text: String) {
    val shape = Radii.pill
    Box(
        Modifier.background(Palette.shine.copy(alpha = 0.05f), shape).border(1.dp, Palette.line2, shape)
            .padding(horizontal = Spacing.medium, vertical = Spacing.small),
    ) {
        Text(text.uppercase(), style = LocalPartyType.current.label.copy(fontSize = 11.sp), color = Palette.tx)
    }
}
