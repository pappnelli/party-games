package hu.partygames.ui.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.Radii

private const val COLUMNS = 4f
private const val ROWS = 2f

/** Places of the maze as column and row; 0 is the cheese, the negative ones are ends of blind alleys. */
private val Places = mapOf(
    5 to (0 to 2), 4 to (0 to 0), 3 to (2 to 0), 2 to (2 to 2), 1 to (4 to 2), 0 to (4 to 0),
    -1 to (3 to 0), -2 to (1 to 1), -3 to (1 to 2),
)

/** The way to the cheese, and the alleys that lead nowhere, one of them ending right beside it. */
private val Walls = listOf(5 to 4, 4 to 3, 3 to 2, 2 to 1, 1 to 0, 3 to -1, 2 to -3)

/** The mouse in a maze with the cheese at the end of the only way through. */
@Composable
internal fun Maze(mouse: Int, language: Language) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(130.dp)) {
        val mark = 44.dp
        val across = (maxWidth - mark) / COLUMNS
        val down = (maxHeight - mark) / ROWS
        Canvas(Modifier.fillMaxSize()) {
            fun at(column: Float, row: Float) = Offset(
                (mark / 2 + across * column).toPx(),
                (mark / 2 + down * row).toPx(),
            )
            fun line(from: Offset, to: Offset) = drawLine(Palette.line2, from, to, 6.dp.toPx(), StrokeCap.Round)
            Walls.forEach { (from, to) ->
                val a = Places.getValue(from)
                val b = Places.getValue(to)
                line(at(a.first.toFloat(), a.second.toFloat()), at(b.first.toFloat(), b.second.toFloat()))
            }
            // The blind alley off the left side of the way.
            line(at(0f, 1f), at(1f, 1f))
        }
        @Composable
        fun Mark(place: Int, text: String, fill: Boolean) {
            val (column, row) = Places.getValue(place)
            Box(
                Modifier.offset(across * column.toFloat(), down * row.toFloat()).size(mark)
                    .background(if (fill) Palette.tx else Palette.yellow, Radii.pill),
                contentAlignment = Alignment.Center,
            ) {
                Text(text, style = LocalPartyType.current.label, color = Palette.ink)
            }
        }
        Mark(0, LocalizedText("sajt", "cheese")[language], fill = false)
        Mark(mouse, LocalizedText("egér", "mouse")[language], fill = true)
    }
}
