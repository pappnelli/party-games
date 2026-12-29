package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import hu.partygames.games.online.table.ColourGrid
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.FixedLetters
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.Radii
import hu.partygames.ui.designsystem.Spacing

private const val HUE_CIRCLE = 360f

/** The part of the grid shown magnified; its cells are large enough for a finger. */
private const val ZOOM_COLUMNS = 6
private const val ZOOM_ROWS = 4

/** Saturation and brightness of the rows, from pale to dark. */
private val Shading = listOf(
    0.18f to 1f,
    0.32f to 1f,
    0.46f to 1f,
    0.62f to 1f,
    0.8f to 1f,
    1f to 1f,
    1f to 0.85f,
    1f to 0.7f,
    1f to 0.55f,
    0.9f to 0.4f,
    0.55f to 0.75f,
    0.5f to 0.5f,
)

private fun shade(grid: ColourGrid, index: Int): Color {
    val (saturation, value) = Shading[index / grid.columns % Shading.size]
    return Color.hsv(index % grid.columns * HUE_CIRCLE / grid.columns, saturation, value)
}

private val CORNER = 6.dp

/** How much larger the chosen cell is drawn. */
private const val LIFT = 1.4f

private fun isMarked(grid: ColourGrid, index: Int, picked: Int?) = index == grid.target || index == picked

private fun cellName(grid: ColourGrid, index: Int) = "${'A' + index % grid.columns}${index / grid.columns + 1}"

/** A small cell has room for one letter: whose it is, or how many chose it. */
private fun initial(names: String): String {
    val all = names.split(", ")
    return if (all.size == 1) names.take(1) else "${all.size}"
}

/** A large cell names one, tells two apart by their first letters and counts more. */
private fun short(names: String): String {
    val all = names.split(", ")
    return when (all.size) {
        1 -> names
        2 -> all.joinToString(" ") { it.take(1) }
        else -> "${all.size}×"
    }
}

/** One colour large enough to look at. */
@Composable
private fun Swatch(grid: ColourGrid, index: Int, height: Dp) {
    Box(
        Modifier.fillMaxWidth().height(height).background(shade(grid, index), Radii.large),
        contentAlignment = Alignment.Center,
    ) {
        if (grid.labels) Tag(cellName(grid, index))
    }
}

@Composable
private fun Tag(text: String) {
    Text(
        text,
        modifier = Modifier.background(Palette.tx.copy(alpha = 0.75f)),
        color = Palette.ink,
        fontSize = 11.sp,
        lineHeight = 12.sp,
        textAlign = TextAlign.Center,
        overflow = TextOverflow.Ellipsis,
    )
}

/** The cells of one window of the grid; framed ones are the target and the tapped cell. */
@Composable
private fun Cells(
    grid: ColourGrid,
    columns: IntRange,
    rows: IntRange,
    picked: Int?,
    gap: Dp,
    text: (Int) -> String?,
    onTap: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        rows.forEach { row ->
            // The row with the chosen cell lies over its neighbours, so the lifted cell is whole.
            val lifted = columns.any { isMarked(grid, row * grid.columns + it, picked) }
            Row(
                Modifier.fillMaxWidth().zIndex(if (lifted) 1f else 0f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                columns.forEach { column ->
                    val index = row * grid.columns + column
                    val marked = isMarked(grid, index, picked)
                    val shape = RoundedCornerShape(CORNER)
                    // A dark ring and a light one: one of them shows on any colour.
                    val framed = if (marked) {
                        Modifier.border(3.dp, Palette.ink, shape).padding(3.dp).border(2.dp, Palette.tx, shape)
                    } else {
                        Modifier
                    }
                    Box(
                        Modifier.weight(1f).aspectRatio(1f)
                            .zIndex(if (marked) 1f else 0f)
                            .graphicsLayer {
                                scaleX = if (marked) LIFT else 1f
                                scaleY = scaleX
                            }
                            .background(shade(grid, index), shape).then(framed)
                            .clickable { onTap(index) },
                        contentAlignment = Alignment.Center,
                    ) {
                        text(index)?.let { Tag(it) }
                    }
                }
            }
        }
    }
}

private fun window(centre: Int, size: Int, all: Int): IntRange {
    val first = (centre - size / 2).coerceIn(0, (all - size).coerceAtLeast(0))
    return first until minOf(first + size, all)
}

/**
 * The whole palette, and under it the surroundings of the tapped cell magnified. The one describing also
 * sees the target large; after the guesses the surroundings of the target are magnified by themselves.
 */
@Composable
internal fun ColourBoard(grid: ColourGrid, confirm: String = "", onPick: ((Int) -> Unit)? = null) = FixedLetters {
    val target = grid.target
    if (grid.single && target != null) Swatch(grid, target, 120.dp)
    val first = target.takeIf { !grid.single }
    var centre by remember(grid) { mutableStateOf(first) }
    var picked by remember(grid) { mutableStateOf<Int?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
        Cells(
            grid,
            0 until grid.columns,
            0 until grid.rows,
            picked,
            2.dp,
            { index -> grid.marks[index]?.let(::initial) },
        ) {
            centre = it
            picked = it
        }
        centre?.let { middle ->
            Cells(
                grid,
                window(middle % grid.columns, ZOOM_COLUMNS, grid.columns),
                window(middle / grid.columns, ZOOM_ROWS, grid.rows),
                picked,
                4.dp,
                { index -> grid.marks[index]?.let(::short) ?: cellName(grid, index).takeIf { grid.labels } },
            ) { picked = it }
        }
        val chosen = picked
        if (onPick != null && chosen != null) {
            Swatch(grid, chosen, 72.dp)
            BigButton(confirm, onClick = { onPick(chosen) })
        }
    }
}
