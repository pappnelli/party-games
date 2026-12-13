package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.games.drawing.Point
import hu.partygames.games.drawing.Stroke
import hu.partygames.games.online.table.Drawing
import hu.partygames.games.online.table.Ink
import hu.partygames.games.online.table.Task
import hu.partygames.games.online.table.gifOf
import hu.partygames.ui.designsystem.BigButton
import kotlinx.coroutines.delay

/** Points per message: small while others watch, so the line grows in front of them. */
private const val LIVE_CHUNK = 12
private const val CHUNK = 150

/** More lines than this need no counter. */
private const val COUNTED = 20
private const val REPLAY_FRAMES = 90
private const val FRAME_MILLIS = 33L

private fun Ink.stroke() = Stroke(points.chunked(2).map { (x, y) -> Point(x, y) }, color)

/** The sheet of the one who draws: every line goes to the server as it is made. */
@Composable
internal fun DrawTask(task: Task.Draw, key: Any, language: Language, send: (List<String>) -> Unit) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val lines = remember(key) { task.drawn.map { it.stroke() }.toMutableStateList() }
    var chosen by remember(key) { mutableStateOf(0) }
    val ink = task.ink ?: chosen
    val left = task.lines - lines.size
    // The fake artist adds a single line in a given colour, and lifting the finger hands it in.
    val single = task.ink != null

    if (!single) InkPicker(chosen) { chosen = it }
    if (!single && task.lines <= COUNTED) Note(t("✏️ $left vonal maradt", "✏️ $left lines left"))
    val draw: ((Stroke, Boolean) -> Unit)? = if (left > 0) {
        { stroke, continuing ->
            if (continuing && lines.isNotEmpty()) {
                lines[lines.lastIndex] = lines.last().copy(points = lines.last().points + stroke.points)
            } else {
                lines.add(stroke)
            }
            val points = stroke.points.joinToString(" ") { "${it.x} ${it.y}" }
            send(listOf("line", points, if (continuing) "more" else "new", "$ink"))
        }
    } else {
        null
    }
    // Above the sheet: dragging on it draws, so whatever is below it is hard to scroll to.
    if (!single) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                SecondaryButton(t("Visszavonás", "Undo")) {
                    if (lines.isNotEmpty()) {
                        lines.removeAt(lines.lastIndex)
                        send(listOf("undo"))
                    }
                }
            }
            Box(Modifier.weight(1f)) {
                BigButton(t("Kész", "Done"), onClick = { send(listOf("done")) }, enabled = lines.isNotEmpty())
            }
        }
    }
    if (task.air) {
        AirSheet(lines, language, ink, LIVE_CHUNK, draw)
    } else {
        DrawingBoard(
            lines,
            ink = ink,
            chunk = if (task.live) LIVE_CHUNK else CHUNK,
            onLift = { if (single) send(listOf("done")) },
            onStroke = draw,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InkPicker(chosen: Int, choose: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Inks.forEachIndexed { index, colour ->
            val ring = if (index == chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
            val width = if (index == chosen) 4.dp else 1.dp
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(colour).border(width, ring, CircleShape)
                    .clickable { choose(index) },
            )
        }
    }
}

/** A drawing to look at; a replayed one draws itself again and can be saved as an animation. */
@Composable
internal fun ShownDrawing(drawing: Drawing, key: Any, language: Language, bigScreen: Boolean) {
    val total = drawing.lines.sumOf { it.points.size / 2 }
    var shown by remember(key) { mutableStateOf(0) }
    if (drawing.replay) {
        LaunchedEffect(key) {
            val step = maxOf(1, total / REPLAY_FRAMES)
            while (shown < total) {
                delay(FRAME_MILLIS)
                shown += step
            }
        }
    }
    var rest = if (drawing.replay) shown else total
    val strokes = drawing.lines.mapNotNull { line ->
        val points = line.stroke().points.take(rest)
        rest -= points.size
        if (points.isEmpty()) null else Stroke(points, line.color)
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        // A TV cannot be scrolled, so the sheet leaves room for what stands around it.
        DrawingBoard(strokes, maxSize = if (bigScreen) 300.dp else 520.dp)
    }
    val platform = LocalPlatform.current
    if (drawing.replay && !bigScreen && total > 0) {
        SecondaryButton(LocalizedText("GIF mentése", "Save as GIF")[language]) {
            platform.shareFile(gifOf(drawing.lines), "rajz.gif", "image/gif")
        }
    }
}
