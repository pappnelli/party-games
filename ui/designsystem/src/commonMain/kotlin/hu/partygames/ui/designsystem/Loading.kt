package hu.partygames.ui.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos

private const val BULB_MILLIS = 2_000
private const val DARKEST = 0.22f
private val BulbColours = listOf(Palette.pink, Palette.gold, Palette.teal, Palette.gold, Palette.pink)

/** A string of party lights that light up one after the other while something is on its way. */
@Composable
fun PartyLights(modifier: Modifier = Modifier) {
    val clock = rememberLoop(BULB_MILLIS)
    // Without movement they are simply all on.
    val still = LocalReducedMotion.current
    Canvas(modifier.size(200.dp, 44.dp)) {
        val step = size.width / BulbColours.size
        BulbColours.forEachIndexed { index, colour ->
            val wave = (1 + cos(2 * PI * (clock.value - index / BulbColours.size.toFloat()))) / 2
            val light = if (still) 1f else DARKEST + (1 - DARKEST) * (wave * wave).toFloat()
            // The string hangs a little in the middle.
            val sag = if (index == 0 || index == BulbColours.lastIndex) 0f else 4.dp.toPx()
            val at = Offset(step * (index + 1f / 2), size.height / 2 + sag)
            val glow = listOf(colour.copy(alpha = light * 0.55f), Color.Transparent)
            drawCircle(Brush.radialGradient(glow, at, 20.dp.toPx()), 20.dp.toPx(), at)
            drawCircle(colour.copy(alpha = light), 6.dp.toPx(), at)
        }
    }
}

/** The lights with a line about what is being waited for. */
@Composable
fun Waiting(text: String) {
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(Spacing.small), Alignment.CenterHorizontally) {
        PartyLights()
        Text(text, style = LocalPartyType.current.bodyM, color = Palette.tx, textAlign = TextAlign.Center)
    }
}

/** The first thing to be seen: a city, the name of the app and its lights. A tap goes on at once. */
@Composable
fun Opening(city: City, line: String, onTap: () -> Unit) {
    Box(Modifier.fillMaxSize().pointerInput(onTap) { detectTapGestures { onTap() } }, Alignment.Center) {
        Backdrop(Scene(city), night = false, quiet = false, beat = null) { 0.dp }
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Party Games", style = LocalPartyType.current.displayL, color = Palette.tx)
            Waiting(line)
        }
    }
}
