package hu.partygames.ui.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke as Outline
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.games.drawing.AirPen
import hu.partygames.games.drawing.Point
import hu.partygames.games.drawing.SHEET
import hu.partygames.games.drawing.Stroke
import hu.partygames.ui.designsystem.NightInks
import hu.partygames.ui.designsystem.Palette

/** The sheet, with the finger instead of the camera for whoever prefers it or has no camera. */
@Composable
internal fun AirSheet(
    strokes: List<Stroke>,
    language: Language,
    ink: Int = 0,
    chunk: Int = Int.MAX_VALUE,
    onStroke: ((Stroke, Boolean) -> Unit)?,
    night: Boolean = false,
) {
    val camera = LocalPlatform.current.air
    var byFinger by remember { mutableStateOf(false) }
    if (camera != null && !byFinger && onStroke != null) {
        AirBoard(camera, strokes, ink, chunk, if (night) NightInks else Inks, onStroke)
        Note(
            LocalizedText(
                "Csípd össze a hüvelyk- és mutatóujjad: rajzolsz. Engedd el: a toll felemelkedik.",
                "Pinch thumb and forefinger to draw. Let go to lift the pen.",
            )[language],
        )
    } else {
        DrawingBoard(strokes, ink = ink, chunk = chunk, night = night, onStroke = onStroke)
    }
    if (camera != null && onStroke != null) {
        val label = if (byFinger) {
            LocalizedText("Rajzolás a levegőben", "Draw in the air")
        } else {
            LocalizedText("Inkább ujjal a képernyőn", "Draw on the screen instead")
        }
        SecondaryButton(label[language]) { byFinger = !byFinger }
    }
}

/** The camera's picture with the lines drawn over it. */
@Composable
private fun AirBoard(
    camera: AirCamera,
    strokes: List<Stroke>,
    ink: Int,
    chunk: Int,
    pens: List<Color>,
    onStroke: (Stroke, Boolean) -> Unit,
) {
    val pen = remember { AirPen() }
    // The pen is plain Kotlin; this tells the canvas that it has moved.
    var frames by remember { mutableIntStateOf(0) }
    val emit = rememberUpdatedState(onStroke)
    val colour = rememberUpdatedState(ink)
    val piece = rememberUpdatedState(chunk)

    Box(
        Modifier.fillMaxWidth().widthIn(max = 520.dp).aspectRatio(1f).clip(RoundedCornerShape(16.dp))
            .background(Palette.deep),
        contentAlignment = Alignment.Center,
    ) {
        camera.Preview(Modifier.fillMaxSize()) { hand ->
            pen.move(hand, piece.value) { points, continuing ->
                emit.value(Stroke(points, colour.value), continuing)
            }
            frames++
        }
        Canvas(Modifier.fillMaxSize()) {
            if (frames < 0) return@Canvas
            val ownColour = pens[ink % pens.size]
            // A white edge keeps dark ink visible over the camera's picture.
            strokes.forEach { airLine(it.points, pens[it.color % pens.size]) }
            airLine(pen.current, ownColour)
            pen.cursor?.let { (at, down) ->
                val centre = Offset(at.x * size.width / SHEET, at.y * size.height / SHEET)
                val radius = size.width / 40
                if (down) {
                    drawCircle(ownColour, radius / 2, centre)
                }
                drawCircle(Palette.tx, radius, centre, style = Outline(radius / 4))
            }
        }
    }
}
