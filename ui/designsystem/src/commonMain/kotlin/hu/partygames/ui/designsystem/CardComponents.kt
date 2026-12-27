package hu.partygames.ui.designsystem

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SuitIcons = listOf("spade", "heart", "diamond", "club")

/** Icon of a suit, in the order spades, hearts, diamonds, clubs. */
fun suitIcon(suit: Int): String = SuitIcons[suit]

private fun red(suit: Int) = suit == 1 || suit == 2

/**
 * A playing card face. A small one sits in a row of a hand, a big one is the card just turned.
 *
 * @param rank what stands in the corner: A, 2 … K.
 */
@Composable
fun PlayCard(rank: String, suit: Int, big: Boolean = false) {
    val shape = RoundedCornerShape(if (big) 16.dp else 10.dp)
    // Pink letters on the pale card are too faint to read, so they are darkened; the suit keeps its pink.
    val ink = if (red(suit)) lerp(Palette.pink, Palette.ink, RED_DEPTH) else Palette.ink
    val grad = if (red(suit)) IconGrad.PINK else IconGrad.INK
    val letters = LocalPartyType.current.displayM.copy(fontSize = if (big) 28.sp else 17.sp, color = ink)
    Box(
        Modifier.size(if (big) 170.dp else 58.dp, if (big) 244.dp else 84.dp)
            .then(if (big) Modifier.rotate(-3f) else Modifier)
            .glow(Palette.green, shape, Glow.HINT)
            .background(Brush.verticalGradient(listOf(Palette.tx, Palette.blush)), shape)
            .padding(if (big) Spacing.medium else 6.dp),
    ) {
        FixedLetters {
            Text(rank, Modifier.align(Alignment.TopStart), style = letters)
            if (big) Text(rank, Modifier.align(Alignment.BottomEnd).rotate(180f), style = letters)
        }
        PartyIcon(
            suitIcon(suit),
            Modifier.align(if (big) Alignment.Center else Alignment.BottomEnd),
            grad,
            size = if (big) 84.dp else 22.dp,
        )
    }
}

private const val RED_DEPTH = 0.35f

/** A card not yet turned up. */
@Composable
fun CardBack() {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier.size(58.dp, 84.dp).background(Palette.surf2, shape)
            .border(2.dp, Palette.green.copy(alpha = 0.6f), shape),
    )
}

/** The steps of a round, the current one lit, the passed ones framed. */
@Composable
fun StepBar(steps: List<String>, current: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
        steps.forEachIndexed { index, step ->
            val look = if (index == current) {
                Modifier.background(Accents.green.brush, Radii.field)
            } else {
                Modifier.border(1.dp, if (index < current) Palette.green else Palette.line2, Radii.field)
            }
            val color = when {
                index == current -> Palette.ink
                index < current -> Palette.green
                else -> Palette.tx3
            }
            Box(
                Modifier.weight(1f).then(look).heightIn(min = 40.dp).padding(horizontal = 2.dp),
                contentAlignment = Alignment.Center,
            ) { WholeWords(step, LocalPartyType.current.label.copy(color = color)) }
        }
    }
}

/** Big tiles to choose with one tap, two side by side. */
@Composable
fun PickTiles(choices: List<Pair<String, String>>, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
        choices.indices.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) {
                pair.forEach { index ->
                    val (icon, name) = choices[index]
                    val color = if (index % 2 == 0) Palette.green else Palette.teal
                    val grad = if (index % 2 == 0) IconGrad.GREEN else IconGrad.TEAL
                    Column(
                        Modifier.weight(1f).glow(color, Radii.large, Glow.HINT)
                            .background(Palette.surf, Radii.large).border(1.5.dp, color, Radii.large)
                            .clickable(role = Role.Button) { onPick(index) }
                            .heightIn(min = 112.dp).padding(Spacing.medium),
                        verticalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        PartyIcon(icon, grad = grad, size = 32.dp)
                        WholeWords(name, LocalPartyType.current.titleM.copy(color = Palette.tx))
                    }
                }
            }
        }
    }
}

/**
 * One horse's track: it stands on the field it has reached.
 *
 * @param backers who bet on it, above the track.
 */
@Composable
fun RaceLane(suit: Int, position: Int, length: Int, backers: String, leading: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (backers.isNotEmpty()) Caption(backers)
        Row(
            Modifier.fillMaxWidth().border(1.dp, Palette.line2, Radii.field).padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // The start is a field of its own, so there is one more than the steps of the track.
            for (field in 0..length) {
                val here = field == position.coerceAtMost(length)
                val look = if (here) {
                    Modifier.background(if (leading) Accents.teal.brush else Accents.green.brush, Radii.field)
                } else {
                    Modifier.background(Palette.shine.copy(alpha = 0.04f), Radii.field)
                }
                Box(Modifier.weight(1f).height(36.dp).then(look), contentAlignment = Alignment.Center) {
                    if (here) PartyIcon(suitIcon(suit), Modifier.width(22.dp), IconGrad.INK, size = 22.dp)
                }
            }
        }
    }
}

/** The kings drawn so far, out of four. */
@Composable
fun CrownMeter(drawn: Int, of: Int, label: String) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Caption(label)
        repeat(of) { index ->
            val on = index < drawn
            Box(
                Modifier.size(38.dp).aspectRatio(1f)
                    .background(Palette.yellow.copy(alpha = if (on) 0.18f else 0f), Radii.field)
                    .border(1.dp, if (on) Palette.yellow else Palette.line2, Radii.field),
                contentAlignment = Alignment.Center,
            ) { if (on) PartyIcon("crown", grad = IconGrad.YELLOW, size = 22.dp) }
        }
        Caption("$drawn / $of")
    }
}
