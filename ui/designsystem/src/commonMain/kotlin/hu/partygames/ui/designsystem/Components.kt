package hu.partygames.ui.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp

/** Set on a screen everybody watches and nobody touches: what does not fit there shrinks, as none can scroll. */
val LocalBigScreen = staticCompositionLocalOf { false }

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

/** Scrollable page with a title and actions pinned to the bottom (one-handed use). */
@Composable
fun PartyScreen(
    title: String,
    bottomBar: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            val big = LocalBigScreen.current
            val width = if (big) BIG_SCREEN_WIDTH else 600.dp
            Column(Modifier.widthIn(max = width).fillMaxSize().padding(horizontal = Spacing.screen)) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = Spacing.large),
                )
                Column(
                    Modifier.weight(1f).fillMaxWidth().then(
                        if (big) {
                            Modifier.clipToBounds().shrinkToFit()
                        } else {
                            Modifier.verticalScroll(rememberScrollState())
                        },
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content,
                )
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    content = bottomBar,
                )
            }
        }
    }
}

@Composable
fun BigButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun SectionCard(accent: Color? = null, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val border = accent?.let { BorderStroke(2.dp, it) }
    val body: @Composable ColumnScope.() -> Unit = {
        Column(
            Modifier.padding(Spacing.large),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
            content = content,
        )
    }
    if (onClick == null) {
        Card(Modifier.fillMaxWidth(), border = border, content = body)
    } else {
        Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), border = border, content = body)
    }
}
