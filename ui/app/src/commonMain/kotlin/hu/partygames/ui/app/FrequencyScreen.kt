package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.games.roles.FrequencyAction
import hu.partygames.games.roles.FrequencyPhase
import hu.partygames.games.roles.FrequencyState
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.ScaleDial
import hu.partygames.ui.designsystem.Shout
import hu.partygames.ui.designsystem.Spacing

@Composable
internal fun FrequencyScreen(play: Play<FrequencyAction, FrequencyState>) {
    val view = play.view
    view.spectrum ?: return
    val round = "${view.round}/${view.totalRounds}"
    val subtitle = when (view.phase) {
        FrequencyPhase.PASS, FrequencyPhase.SECRET -> play.t("a cél", "the target")
        FrequencyPhase.GUESS -> play.t("tipp", "guess")
        FrequencyPhase.REVEAL -> play.t("eredmény", "result")
    }

    GameFrame(
        play = play,
        title = gameName(play.language, round),
        end = FrequencyAction.End,
        heading = deckHeading(subtitle, "$round · ${view.teamScore} ${play.t("pont", "points")}"),
        moment = "$round · ${view.teamScore}",
        actions = { FrequencyButtons(play) },
    ) {
        when (view.phase) {
            FrequencyPhase.PASS -> HandOver(view.psychic) { play.send(FrequencyAction.ShowTarget) }

            FrequencyPhase.SECRET -> {
                val language = view.psychic.language
                fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
                OnlyFor(view.psychic)
                Ends(play, language)
                ScaleDial(guess = null, target = view.target, zones = view.zones)
                Centered(t("Jegyezd meg a célt, és találj ki egy kulcsszót!", "Remember the target, think of a clue!"))
            }

            FrequencyPhase.GUESS -> {
                Ends(play, play.language)
                Centered(
                    play.t(
                        "${view.psychic.name} mondja a kulcsszót, ti tekerjétek! Húzd vagy koppints a skálára.",
                        "${view.psychic.name} gives the clue, you turn the dial: drag or tap.",
                    ),
                )
                ScaleDial(view.guess, null, view.zones, "${play.t("Tipp", "Guess")} ${view.guess}") {
                    play.send(FrequencyAction.Turn(it))
                }
            }

            FrequencyPhase.REVEAL -> {
                Ends(play, play.language)
                ScaleDial(view.guess, view.target, view.zones, "${play.t("Tipp", "Guess")} ${view.guess}")
                Shout("star", "+${view.points} ${play.t("pont", "points")}", Accents.yellow, IconGrad.YELLOW)
            }
        }
    }
}

@Composable
private fun FrequencyButtons(play: Play<FrequencyAction, FrequencyState>) {
    val view = play.view
    val (text, action) = when (view.phase) {
        FrequencyPhase.SECRET -> view.psychic.t("Elrejtem a célt", "Hide the target") to FrequencyAction.HideTarget
        FrequencyPhase.GUESS -> play.t("Ez a tippünk", "Lock it in") to FrequencyAction.Lock
        FrequencyPhase.REVEAL -> play.t("Következő", "Next") to FrequencyAction.Next
        FrequencyPhase.PASS -> return
    }
    BigButton(text, onClick = { play.send(action) })
}

/** The two extremes, side by side where they fit, under one another where they do not. */
@Composable
private fun Ends(play: Play<FrequencyAction, FrequencyState>, language: Language) {
    val view = play.view
    val spectrum = view.spectrum ?: return
    val ends = spectrum.text[language].split('|')
    BadCardButton(spectrum.text, language)
    val others = if (language == play.language) otherLanguages(view.players, language) else emptyList()
    val (left, right) = ends.indices.map { side ->
        (listOf(ends[side]) + others.map { spectrum.text[it].split('|')[side] }).joinToString(" / ")
    }
    val style = LocalPartyType.current.bodyL.copy(fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
    // Each end has its own half, so that a long one can only break on its own side.
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.large)) {
        Text("‹ $left", Modifier.weight(1f), style = style, color = Palette.teal)
        Text("$right ›", Modifier.weight(1f), style = style.copy(textAlign = TextAlign.End), color = Palette.pink)
    }
}
