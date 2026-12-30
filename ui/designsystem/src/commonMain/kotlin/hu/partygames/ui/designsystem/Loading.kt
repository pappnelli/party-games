package hu.partygames.ui.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos

private const val BULB_MILLIS = 2_000
private const val DARKEST = 0.22f

/** The cards of the app icon, in the measures of its drawing: a card is 30.4 wide, its picture 44 with the shadow. */
private val OpeningCards = listOf("card_lips", "card_cocktail", "card_dice")
private val UNIT = 3.dp
private const val CARD_STEP = 31.2f
private const val ROW_TILT = -15f
private const val DEAL_MILLIS = 3_600
private val LIFT = 9.dp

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

/** The three cards of the app icon; one after the other they lift a little. */
@Composable
private fun IconCards() {
    val clock = rememberLoop(DEAL_MILLIS)
    val still = LocalReducedMotion.current
    Box(Modifier.size(UNIT * 100, UNIT * 80).rotate(ROW_TILT), Alignment.Center) {
        OpeningCards.forEachIndexed { index, name ->
            Image(
                picture(name),
                contentDescription = null,
                Modifier.offset(x = UNIT * (CARD_STEP * (index - 1))).requiredSize(UNIT * 44, UNIT * 68).graphicsLayer {
                    val turn = cos(2 * PI * (clock.value - (index + 1f) / (OpeningCards.size + 1)))
                    translationY = if (still) 0f else -LIFT.toPx() * turn.coerceAtLeast(0.0).toFloat()
                },
            )
        }
    }
}

/** The first thing to be seen: the app icon grown to the whole screen. A tap goes on at once. */
@Composable
fun Opening(line: String, onTap: () -> Unit) {
    Box(Modifier.fillMaxSize().pointerInput(onTap) { detectTapGestures { onTap() } }, Alignment.Center) {
        Image(
            picture("opening_city"),
            contentDescription = null,
            Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IconCards()
            Text("Party Games", style = LocalPartyType.current.displayL, color = Palette.tx)
            Text(line, style = LocalPartyType.current.bodyM, color = Palette.tx, textAlign = TextAlign.Center)
        }
    }
}
