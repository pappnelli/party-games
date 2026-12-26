package hu.partygames.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** The pens on the dark sheet; the first one is what a lone drawer starts with. */
val NightInks = listOf(
    Palette.yellow,
    Palette.pink,
    Palette.teal,
    Palette.green,
    Palette.tx,
    Palette.violet,
    Palette.orange,
    Palette.magenta,
    Palette.blue,
    Palette.coral,
)

/** The word only the holder of the phone may read. */
@Composable
fun SecretWord(label: String, word: String, icon: String = "paint-brush") {
    Row(
        Modifier.fillMaxWidth().background(Palette.yellow.copy(alpha = 0.06f), Radii.large)
            .border(1.dp, Palette.yellow.copy(alpha = 0.55f), Radii.large).padding(Spacing.large),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Caption(label, Palette.yellow)
            WholeWords(word, LocalPartyType.current.titleL.copy(color = Palette.yellow), align = TextAlign.Start)
        }
        PartyIcon(icon, grad = IconGrad.YELLOW, size = 34.dp)
    }
}

/** The ways of showing a word, with the one drawn for this turn lit. Nothing to choose: it only tells. */
@Composable
fun WayTiles(ways: List<Pair<String, String>>, current: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
        ways.forEachIndexed { index, (icon, name) ->
            val lit = index == current
            val look = if (lit) {
                Modifier.glow(Palette.teal, Radii.medium, Glow.HINT).background(Accents.teal.brush, Radii.medium)
            } else {
                Modifier.background(Palette.shine.copy(alpha = 0.04f), Radii.medium)
                    .border(1.dp, Palette.line2, Radii.medium)
            }
            Column(
                Modifier.weight(1f).then(look).heightIn(min = 96.dp).padding(Spacing.small),
                verticalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PartyIcon(icon, grad = if (lit) IconGrad.INK else IconGrad.YELLOW, size = 30.dp)
                val style = LocalPartyType.current.button.copy(color = if (lit) Palette.ink else Palette.tx2)
                WholeWords(name, style)
            }
        }
    }
}

/** Round pens to choose from, each a 48 dp target. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SwatchRow(colors: List<Color>, chosen: Int, description: (Int) -> String, onChoose: (Int) -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
        colors.forEachIndexed { index, color ->
            val lit = index == chosen
            Box(
                Modifier.size(Heights.touch)
                    .selectable(lit, role = Role.RadioButton) { onChoose(index) }
                    .semantics { contentDescription = description(index) }
                    .then(if (lit) Modifier.border(2.dp, Palette.teal, CircleShape) else Modifier)
                    .padding(5.dp).background(color, CircleShape),
            )
        }
    }
}

/** Whose line is which colour. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InkLegend(names: List<String>) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        names.forEachIndexed { index, name ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(10.dp).background(NightInks[index % NightInks.size], CircleShape))
                Text(name, style = LocalPartyType.current.bodyM, color = Palette.tx2)
            }
        }
    }
}
