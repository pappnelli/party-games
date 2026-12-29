package hu.partygames.ui.designsystem

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Set on a screen everybody watches and nobody touches: what does not fit there shrinks, as none can scroll. */
val LocalBigScreen = staticCompositionLocalOf { false }

/** How wide a page may grow; a wide browser window allows more than a phone's column. */
val LocalContentWidth = staticCompositionLocalOf { 600.dp }

/** The window is wider than the page: what reaches from edge to edge on a phone gets rounded ends here. */
val LocalRoomy = staticCompositionLocalOf { false }

/** A television is wider than a phone, so more fits in a line. */
private val BIG_SCREEN_WIDTH = 880.dp

/** Measures the content as tall as it likes, scales it down until the whole of it shows, and centres a short one. */
private fun Modifier.shrinkToFit() = layout { measurable, constraints ->
    val content = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
    val scale = minOf(1f, constraints.maxHeight.toFloat() / content.height.coerceAtLeast(1))
    layout(constraints.maxWidth, constraints.maxHeight) {
        val left = (constraints.maxHeight - content.height * scale) / 2
        content.placeWithLayer(0, left.toInt()) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0.5f, 0f)
        }
    }
}

/** What stands at the top of a screen. */
data class Heading(
    val subtitle: String? = null,
    /** A few words at the right: a round counter, a room code, a length. */
    val code: String? = null,
    val onBack: (() -> Unit)? = null,
    val backLabel: String? = null,
    val backIcon: String = "caret-left",
    /** What stands at the right of the title, in place of the words. */
    val trailing: (@Composable () -> Unit)? = null,
    /** A dimmed background for what happens with eyes closed. */
    val night: Boolean = false,
    /** The title is only a small reminder in the middle: the page has something larger of its own to say. */
    val small: Boolean = false,
    /** The page stands on the bottom of the screen, near the thumb, and leaves the top to the picture. */
    val low: Boolean = false,
    /** Changes with every card or round; now and then the figures behind the game change with it. */
    val beat: String? = null,
    /** Another scene than that of the screens around. */
    val scene: Scene? = null,
)

/** Scrollable page with a header and actions pinned to the bottom (one-handed use). */
@Composable
fun PartyScreen(
    title: String,
    bottomBar: @Composable ColumnScope.() -> Unit = {},
    heading: Heading = Heading(),
    /** Held by the caller where the place has to survive leaving the screen. */
    scroll: ScrollState = rememberScrollState(),
    /** The tabs of the app, along the very bottom. */
    tabs: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scene = heading.scene ?: LocalScene.current
    var room by remember { mutableStateOf(0.dp) }
    val secrets = remember { mutableIntStateOf(0) }
    CompositionLocalProvider(
        LocalContentColor provides Palette.tx,
        LocalScene provides scene,
        LocalSecrets provides secrets,
    ) {
        // The picture behind breathes a little over the edges, which must not reach the list beside the page.
        Box(Modifier.fillMaxSize().clipToBounds().background(Palette.bg)) {
            Backdrop(scene, heading.night, quiet = !heading.low, heading.beat) { room }
            val edges = Modifier.fillMaxSize().secretEdges(secrets.intValue > 0)
            Box(edges.safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
                val big = LocalBigScreen.current
                val width = if (big) BIG_SCREEN_WIDTH else LocalContentWidth.current
                Column(Modifier.widthIn(max = width).fillMaxSize()) {
                    if (title.isNotEmpty() || heading.onBack != null || heading.trailing != null) Header(title, heading)
                    val part = Modifier.weight(1f).fillMaxWidth()
                    if (big) {
                        Column(part.clipToBounds().shrinkToFit().page(), PageGap, content = content)
                    } else {
                        Page(part, heading.low, scroll, { room = it }, content)
                    }
                    ActionBar(bottomBar)
                    tabs?.invoke()
                }
            }
        }
    }
}

private val PageGap = Arrangement.spacedBy(Spacing.medium)

private fun Modifier.page() = padding(start = Spacing.screen, end = Spacing.screen, top = 6.dp, bottom = Spacing.medium)

/** The part that scrolls. It tells through [onRoom] how much empty space there is over the words. */
@Composable
private fun Page(
    modifier: Modifier,
    low: Boolean,
    scroll: ScrollState,
    onRoom: (Dp) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier) {
        val high = maxHeight
        val density = LocalDensity.current
        Column(
            Modifier.fillMaxWidth().fadingEdges(scroll).verticalScroll(scroll).heightIn(min = high),
            if (low) Arrangement.Bottom else Arrangement.Top,
        ) {
            val measured = Modifier.onSizeChanged {
                val left = high - with(density) { it.height.toDp() }
                onRoom(if (low) left else 0.dp)
            }
            Column(measured.page(), PageGap, content = content)
        }
    }
}

/** Words that scroll away melt into the picture instead of being cut off. */
private fun Modifier.fadingEdges(scroll: ScrollState) = if (Performance.lowPower) {
    this
} else {
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val edge = 18.dp.toPx()
        val ends = listOf(Color.Transparent, Color.Black)
        val top = minOf(edge, scroll.value.toFloat())
        val bottom = minOf(edge, (scroll.maxValue - scroll.value).toFloat())
        if (top > 0f) {
            drawRect(Brush.verticalGradient(ends, 0f, top), size = size.copy(height = top), blendMode = BlendMode.DstIn)
        }
        if (bottom > 0f) {
            val from = size.height - bottom
            val fade = Brush.verticalGradient(ends.reversed(), from, size.height)
            drawRect(fade, Offset(0f, from), size.copy(height = bottom), blendMode = BlendMode.DstIn)
        }
    }
}

private const val CROWDED = 1.3f

@Composable
private fun Header(title: String, heading: Heading) {
    // With large letters the words at the right would squeeze the title to a letter a line: they go under it.
    val below = LocalDensity.current.fontScale > CROWDED && !heading.small
    Row(
        Modifier.fillMaxWidth().padding(start = Spacing.screen, end = Spacing.screen, top = 10.dp, bottom = 6.dp)
            .heightIn(min = Heights.touch),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (heading.onBack != null) {
            RoundIconButton(heading.backIcon, heading.backLabel.orEmpty(), heading.onBack)
        } else if (heading.small) {
            Spacer(Modifier.width(Heights.touch))
        }
        Column(Modifier.weight(1f)) {
            if (heading.small) SmallTitle(title, heading.subtitle) else LargeTitle(title, heading.subtitle, below)
            if (below) Corner(heading)
        }
        if (!below) Box(Modifier.widthIn(min = Heights.touch), Alignment.CenterEnd) { Corner(heading) }
    }
}

@Composable
private fun LargeTitle(title: String, subtitle: String?, free: Boolean) {
    val type = LocalPartyType.current
    val lines = if (free) Int.MAX_VALUE else 1
    WholeWords(title, type.displayM.copy(color = Palette.tx), align = TextAlign.Start, lines = lines)
    subtitle?.let { Text(it, style = type.subtitle.copy(fontSize = 15.sp, lineHeight = 19.sp), color = Palette.tx2) }
}

@Composable
private fun SmallTitle(title: String, subtitle: String?) {
    val type = LocalPartyType.current
    val style = type.bodyM.copy(fontWeight = FontWeight.Medium, color = Palette.tx)
    WholeWords(title, style, Modifier.fillMaxWidth(), lines = 1)
    subtitle?.let {
        val quiet = type.label.copy(fontWeight = FontWeight.Normal, color = Palette.tx2)
        WholeWords(it, quiet, Modifier.fillMaxWidth(), lines = 1)
    }
}

@Composable
private fun Corner(heading: Heading) {
    val style = LocalPartyType.current.bodyM.copy(fontWeight = FontWeight.Medium)
    heading.code?.let { Text(it, style = style, color = Palette.tx, textAlign = TextAlign.End) }
    heading.trailing?.invoke()
}

/** The pinned actions. */
@Composable
private fun ActionBar(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(start = Spacing.screen, end = Spacing.screen, top = 4.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

/** The large words of a page that has a small heading: the name of a game, a winner. */
@Composable
fun BigTitle(text: String, size: Int = 64, light: Color? = null, align: TextAlign = TextAlign.Start) {
    val style = LocalPartyType.current.displayL.copy(
        fontSize = size.sp,
        lineHeight = (size * TIGHT).sp,
        color = Palette.tx,
    )
    WholeWords(text, style.lit(light ?: Palette.shadow), Modifier.fillMaxWidth(), align)
}

private const val TIGHT = 1.08f
