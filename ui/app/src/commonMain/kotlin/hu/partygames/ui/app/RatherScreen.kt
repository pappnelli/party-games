package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import hu.partygames.games.writing.RatherAction
import hu.partygames.games.writing.RatherPhase
import hu.partygames.games.writing.RatherState
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.ChipRow
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.ResultBar
import hu.partygames.ui.designsystem.Shout
import hu.partygames.ui.designsystem.VersusPicker
import hu.partygames.ui.designsystem.WarnRow

@Composable
internal fun WouldYouRatherScreen(play: Play<RatherAction, RatherState>) {
    val view = play.view
    val card = view.card ?: return
    val round = "${view.round}/${view.totalRounds}"
    val result = view.phase == RatherPhase.RESULT

    GameFrame(
        play = play,
        title = gameName(play.language, round),
        end = RatherAction.End,
        heading = deckHeading(
            if (result) play.t("eredmény", "result") else play.t("szavazás", "vote"),
            if (result) "result" else "vote!",
            round,
        ),
        moment = round,
        actions = {
            if (result) {
                BigButton(play.t("Következő", "Next"), { play.send(RatherAction.Next) }, accent = Accents.teal)
            }
        },
    ) {
        when (view.phase) {
            RatherPhase.PASS -> HandOver(view.players[view.voter], Accents.teal) { play.send(RatherAction.Start) }

            RatherPhase.CHOOSE -> {
                val voter = view.players[view.voter]
                val options = card.text[voter.language].split('|')
                Shout("shuffle", voter.t("Ezt vagy azt?", "Would you rather?"), Accents.teal, IconGrad.TEAL)
                Centered(voter.t("Titkosan szavazz, aztán add tovább.", "Vote in secret, then pass it on."))
                VersusPicker(options[0], options[1], { play.send(RatherAction.Choose(it == 0)) })
                BadCardButton(card.text, voter.language)
            }

            RatherPhase.RESULT -> {
                val total = (view.first + view.second).coerceAtLeast(1)
                listOf(view.first, view.second).forEachIndexed { side, count ->
                    val text = shared(view.players, play.language) { card.text[it].split('|')[side] }
                    val accent = if (side == 0) Accents.teal else Accents.pink
                    ResultBar(if (side == 0) "A" else "B", text, count, count.toFloat() / total, accent) {
                        if (!view.anonymous) {
                            ChipRow {
                                view.players.filter { view.votes[it.id] == (side == 0) }
                                    .forEach { Chip(it.name, onClick = null) }
                            }
                        }
                    }
                }
                BadCardButton(card.text, play.language)
                WarnRow(
                    play.t("A kisebbség fizet, vagy megvédi a döntését.", "The minority pays, or defends it."),
                    "beer-stein",
                )
            }
        }
    }
}
