package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.games.online.table.ColourGrid
import hu.partygames.games.online.table.Task
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.FixedLetters
import hu.partygames.ui.designsystem.Glow
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.Radii
import hu.partygames.ui.designsystem.glow
import kotlinx.coroutines.delay

private const val FRAME_MILLIS = 16L
private const val HUE_CIRCLE = 360f

/** Saturation and brightness of the rows, from pale to dark. */
private val Shading = listOf(
    0.25f to 1f,
    0.45f to 1f,
    0.7f to 1f,
    1f to 1f,
    1f to 0.8f,
    1f to 0.6f,
    0.9f to 0.4f,
    0.55f to 0.55f,
)

private fun shade(grid: ColourGrid, index: Int): Color {
    val (saturation, value) = Shading[index / grid.columns % Shading.size]
    return Color.hsv(index % grid.columns * HUE_CIRCLE / grid.columns, saturation, value)
}

private fun cellName(grid: ColourGrid, index: Int) = "${'A' + index % grid.columns}${index / grid.columns + 1}"

/** One colour large enough to look at. */
@Composable
private fun Swatch(grid: ColourGrid, index: Int, height: Dp) {
    Box(
        Modifier.fillMaxWidth().height(height).background(shade(grid, index), Radii.large),
        contentAlignment = Alignment.Center,
    ) {
        if (grid.labels) {
            Text(cellName(grid, index), Modifier.background(Palette.tx.copy(alpha = 0.75f)), color = Palette.ink)
        }
    }
}

/** A cell has room for one name; several are told apart by their first letters. */
private fun short(names: String): String {
    val all = names.split(", ")
    return when (all.size) {
        1 -> names
        2 -> all.joinToString(" ") { it.take(1) }
        else -> "${all.size}×"
    }
}

/** The colour grid; the target gets a white frame and chosen cells show who chose them. */
@Composable
internal fun ColourBoard(grid: ColourGrid, confirm: String = "", onPick: ((Int) -> Unit)? = null) = FixedLetters {
    val target = grid.target
    // The one describing sees the colour large and also where it sits among the others.
    if (grid.single && target != null) Swatch(grid, target, 120.dp)
    // A cell is small: the tapped one is shown large and sent only when confirmed.
    var picked by remember(grid) { mutableStateOf<Int?>(null) }
    repeat(grid.rows) { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            repeat(grid.columns) { column ->
                val index = row * grid.columns + column
                val color = shade(grid, index)
                val marked = index == grid.target || index == picked
                val framed = if (marked) Modifier.border(3.dp, Palette.tx) else Modifier
                val tappable = if (onPick != null) Modifier.clickable { picked = index } else Modifier
                Box(
                    Modifier.weight(1f).aspectRatio(1f).background(color).then(framed).then(tappable),
                    contentAlignment = Alignment.Center,
                ) {
                    val text = grid.marks[index]?.let(::short) ?: cellName(grid, index).takeIf { grid.labels }
                    if (text != null) {
                        Text(
                            text,
                            fontSize = 11.sp,
                            lineHeight = 12.sp,
                            color = Palette.ink,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.background(Palette.tx.copy(alpha = 0.75f)),
                        )
                    }
                }
            }
        }
    }
    val chosen = picked
    if (onPick != null && chosen != null) {
        Swatch(grid, chosen, 96.dp)
        BigButton(confirm, onClick = { onPick(chosen) })
    }
}

/** Turns green when the game's clock reaches [goAt]; pressing earlier counts as a false start. */
@Composable
internal fun Buzzer(goAt: Long, key: Any, language: Language, now: () -> Long, onPress: () -> Unit) {
    var go by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key) {
        while (now() < goAt) delay(FRAME_MILLIS)
        go = true
    }
    val label = if (go) LocalizedText("MOST!", "NOW!") else LocalizedText("Várj…", "Wait…")
    val shape = Radii.large
    val look = if (go) {
        Modifier.glow(Palette.green, shape, Glow.SPOTLIGHT).background(Accents.green.brush, shape)
    } else {
        Modifier.background(Palette.surf, shape).border(2.dp, Palette.violet, shape)
    }
    Box(
        Modifier.fillMaxWidth().height(260.dp).then(look).clickable(role = Role.Button, onClick = onPress),
        contentAlignment = Alignment.Center,
    ) {
        Text(label[language], style = LocalPartyType.current.displayL, color = if (go) Palette.ink else Palette.tx)
    }
}
