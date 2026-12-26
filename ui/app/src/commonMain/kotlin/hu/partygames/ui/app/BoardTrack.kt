package hu.partygames.ui.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import hu.partygames.games.online.table.Die
import hu.partygames.games.online.table.Square
import hu.partygames.games.online.table.TableView
import hu.partygames.ui.designsystem.FixedLetters
import hu.partygames.ui.designsystem.Glow
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.glow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

private const val COLUMNS = 6
private const val TV_COLUMNS = 11
private const val DIE_FRAMES = 9
private const val FRAME_MILLIS = 70L
private const val TUMBLE_MILLIS = (DIE_FRAMES * FRAME_MILLIS).toInt()
private const val STEP_MILLIS = 220
private const val PAWNS_IN_ROW = 4
private const val FACES = 6
private const val TURN_PER_FRAME = 40f
private const val HOP = 0.3f
private const val PAWN = 0.38f
private const val ICON = 0.42f

private val PawnColours = listOf(
    Palette.pink, Palette.teal, Palette.yellow, Palette.blue, Palette.green, Palette.orange,
    Palette.violet, Palette.coral, Palette.tx, Palette.magenta, Palette.amber, Palette.blush,
)

/** The die and the winding way from start to finish, with the pawns walking on it; a TV gets more columns. */
@Composable
internal fun BoardTrack(view: TableView, bigScreen: Boolean) {
    val squares = view.track
    if (squares.isEmpty()) return
    // A roll made before the board appeared is only shown, not thrown again.
    val before = remember { view.die?.number }
    view.die?.let { Box(Modifier.fillMaxWidth(), Alignment.Center) { RolledDie(it, it.number != before) } }
    BoxWithConstraints(Modifier.fillMaxWidth(), Alignment.Center) {
        val columns = if (bigScreen) TV_COLUMNS else COLUMNS
        val way = Way(columns, min(maxWidth / columns, if (bigScreen) 72.dp else 64.dp))
        val rows = (squares.size + columns - 1) / columns
        Box(Modifier.size(way.cell * columns, way.cell * rows)) {
            Road(way, squares.size)
            squares.forEachIndexed { index, square -> Field(way, index, square) }
            view.players.forEachIndexed { player, who ->
                val place = squares.indexOfFirst { player in it.who }
                if (place >= 0) key(who.id) { Pawn(way, place, player, view.players.size, who.name) }
            }
        }
    }
}

/** Where the squares lie: row by row, turning back at the end of each. */
private class Way(val columns: Int, val cell: Dp) {
    fun corner(index: Int): DpOffset {
        val row = index / columns
        val inRow = index % columns
        val column = if (row % 2 == 0) inRow else columns - 1 - inRow
        return DpOffset(cell * column, cell * row)
    }
}

@Composable
private fun Road(way: Way, count: Int) {
    val colour = Palette.orange.copy(alpha = 0.45f)
    Canvas(Modifier.size(way.cell * way.columns, way.cell * ((count + way.columns - 1) / way.columns))) {
        fun centre(index: Int) = way.corner(index).let {
            Offset((it.x + way.cell / 2).toPx(), (it.y + way.cell / 2).toPx())
        }
        for (index in 1 until count) {
            drawLine(colour, centre(index - 1), centre(index), strokeWidth = 10.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun Field(way: Way, index: Int, square: Square) {
    val corner = way.corner(index)
    val shape = RoundedCornerShape(12.dp)
    val here = if (square.current) Modifier.glow(Palette.orange, shape, Glow.HINT) else Modifier
    Box(
        Modifier.offset(corner.x, corner.y).size(way.cell).padding(5.dp).then(here)
            .background(Palette.surf2, shape)
            .border(if (square.current) 2.dp else 1.dp, if (square.current) Palette.orange else Palette.line2, shape),
        contentAlignment = Alignment.Center,
    ) {
        val grad = if (square.current) IconGrad.ORANGE else IconGrad.LIGHT
        PartyIcon(square.icon, grad = grad, size = way.cell * ICON)
    }
}

/** A token with the player's initial; it hops from square to square once the die has stopped. */
@Composable
private fun Pawn(way: Way, place: Int, player: Int, players: Int, name: String) {
    val at = remember { Animatable(place.toFloat()) }
    LaunchedEffect(place) {
        val steps = abs(place - at.value).toInt()
        if (steps > 0) {
            at.animateTo(place.toFloat(), tween(steps * STEP_MILLIS, TUMBLE_MILLIS, LinearEasing))
        }
    }
    val from = at.value.toInt()
    val part = at.value - from
    val start = way.corner(from)
    val end = way.corner(if (part > 0f) from + 1 else from)
    val size = way.cell * PAWN
    // Pawns on the same square stand side by side, as far apart as the square allows.
    val gap = (way.cell - size) / (minOf(players, PAWNS_IN_ROW) - 1).coerceAtLeast(1)
    val aside = gap * (player % PAWNS_IN_ROW)
    val below = way.cell - size - size * 0.55f * (player / PAWNS_IN_ROW)
    val hop = way.cell * HOP * sin(part * PI).toFloat()
    Box(
        Modifier
            .offset(start.x + (end.x - start.x) * part + aside, start.y + (end.y - start.y) * part + below - hop)
            .size(size)
            .background(PawnColours[player % PawnColours.size], CircleShape)
            .border(1.dp, Palette.ink, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        FixedLetters {
            Text(name.take(1), style = LocalPartyType.current.label, color = Palette.ink, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RolledDie(die: Die, throwIt: Boolean) {
    var face by remember { mutableStateOf(die.value) }
    var turn by remember { mutableStateOf(0f) }
    LaunchedEffect(die.number) {
        if (throwIt) {
            repeat(DIE_FRAMES) { frame ->
                face = Random.nextInt(1, FACES + 1)
                turn = (DIE_FRAMES - frame) * TURN_PER_FRAME
                delay(FRAME_MILLIS)
            }
        }
        face = die.value
        turn = 0f
    }
    Canvas(
        Modifier.padding(4.dp).size(52.dp).graphicsLayer { rotationZ = turn }
            .background(Palette.tx, RoundedCornerShape(10.dp)),
    ) {
        pips(face).forEach { (x, y) ->
            drawCircle(Palette.ink, size.width * 0.085f, Offset(size.width * x, size.height * y))
        }
    }
}

/** Where the dots of a die's face are, as parts of its side. */
private fun pips(face: Int): List<Pair<Float, Float>> {
    val low = 0.25f
    val mid = 0.5f
    val high = 0.75f
    val corners = listOf(low to low, high to high, high to low, low to high)
    val pairs = when (face) {
        1 -> emptyList()
        2, 3 -> corners.take(2)
        4, 5 -> corners
        else -> corners + listOf(low to mid, high to mid)
    }
    return if (face % 2 == 1) pairs + (mid to mid) else pairs
}
