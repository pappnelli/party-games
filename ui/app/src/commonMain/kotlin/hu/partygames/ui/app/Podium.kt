package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.ui.designsystem.FixedLetters
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.NeonWord
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.Radii
import hu.partygames.ui.designsystem.Shout
import hu.partygames.ui.designsystem.Spacing

private const val STEPS = 3

/** The end of a game on the big screen: the champion in lights and the first three on their steps. */
@Composable
internal fun Podium(players: List<Player>, scores: Map<PlayerId, Int>, language: Language) {
    val type = LocalPartyType.current
    val ranking = players.sortedByDescending { scores[it.id] ?: 0 }
    // Nobody has won a game in which nobody scored.
    val champion = ranking.firstOrNull()?.takeIf { (scores[it.id] ?: 0) > 0 }
    if (champion == null) {
        Shout("flag-checkered", LocalizedText("Vége a játéknak", "Game over")[language])
        return
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(LocalizedText("a győztes", "the winner")[language], style = type.subtitle, color = Palette.blush)
        NeonWord(champion.name)
    }
    // Second, first, third: the winner stands in the middle.
    val places = listOf(1, 0, 2).filter { it < ranking.size }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.Bottom,
    ) {
        places.forEach { place ->
            Step(place, ranking[place].name, scores[ranking[place].id] ?: 0, Modifier.weight(1f))
        }
    }
    val rest = ranking.drop(STEPS)
    if (rest.isNotEmpty()) {
        val line = rest.withIndex().map { (index, player) ->
            "${index + STEPS + 1}. ${player.name} · ${scores[player.id] ?: 0}"
        }
        Centered(line.joinToString("   "))
    }
}

@Composable
private fun Step(place: Int, name: String, score: Int, modifier: Modifier) {
    val type = LocalPartyType.current
    val colour = listOf(Palette.gold, Palette.teal, Palette.violet)[place]
    val height = listOf(240.dp, 200.dp, 170.dp)[place]
    Box(
        modifier.height(height).background(colour.copy(alpha = 0.18f), Radii.medium)
            .border(1.dp, colour, Radii.medium).padding(Spacing.medium),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // A fixed disc, so its letter does not grow out of it.
            Box(Modifier.size(56.dp).background(colour, CircleShape), contentAlignment = Alignment.Center) {
                FixedLetters { Text(name.take(1).uppercase(), style = type.titleL, color = Palette.ink) }
            }
            Text("${place + 1}. $name", style = type.titleM, color = Palette.tx)
            Text("$score", style = type.numberL, color = colour)
        }
    }
}
