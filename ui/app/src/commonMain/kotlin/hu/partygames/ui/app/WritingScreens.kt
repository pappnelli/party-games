package hu.partygames.ui.app

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import hu.partygames.core.content.LocalizedText
import hu.partygames.games.writing.RatherAction
import hu.partygames.games.writing.RatherPhase
import hu.partygames.games.writing.RatherState
import hu.partygames.games.writing.WritingAction
import hu.partygames.games.writing.WritingPhase
import hu.partygames.games.writing.WritingState
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.SectionCard

/** @param fields labels of the lines to type; with several lines the last one is the lie. */
@Composable
internal fun WritingScreen(play: Play<WritingAction, WritingState>, fields: List<LocalizedText>) {
    val view = play.view

    GameFrame(play = play, title = "✍️", end = WritingAction.End) {
        when (view.phase) {
            WritingPhase.WRITE -> {
                val writer = view.players[view.writer]
                if (!view.writing) {
                    HandOver(writer) { play.send(WritingAction.Start) }
                } else {
                    view.prompt?.let {
                        BilingualCard(listOf(writer), writer.language, it.text) { language -> it.text[language] }
                    }
                    val typed = remember(view.writer) { mutableStateListOf(*Array(fields.size) { "" }) }
                    fields.forEachIndexed { index, label ->
                        OutlinedTextField(
                            value = typed[index],
                            onValueChange = { typed[index] = it.take(120) },
                            label = { Text(label[writer.language]) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    BigButton(
                        writer.t("Kész, elrejtem", "Done, hide it"),
                        onClick = { play.send(WritingAction.Submit(typed.toList())) },
                        enabled = typed.all { it.isNotBlank() },
                    )
                }
            }

            WritingPhase.GUESS, WritingPhase.REVEAL -> {
                val entry = view.entry ?: return@GameFrame
                val revealed = view.phase == WritingPhase.REVEAL
                val lie = fields.size - 1
                Note("${view.index + 1}/${view.order.size}")
                if (fields.size > 1) Headline(view.author?.name.orEmpty())
                view.lineOrder.forEach { line ->
                    SectionCard {
                        val mark = if (revealed && fields.size > 1 && line == lie) "🤥 " else ""
                        Text(mark + entry.lines[line], style = MaterialTheme.typography.titleLarge)
                    }
                }
                if (!revealed) {
                    Note(
                        if (fields.size > 1) {
                            play.t("Melyik a kamu? Tippeljetek, aztán fedjük fel!", "Which one is the lie? Guess!")
                        } else {
                            play.t("Ki írhatta? Tippeljetek, aztán fedjük fel!", "Who wrote it? Guess!")
                        },
                    )
                    BigButton(play.t("Fedd fel", "Reveal"), onClick = { play.send(WritingAction.Reveal) })
                } else {
                    if (fields.size == 1) Headline(view.author?.name.orEmpty())
                    Note(play.t("Koppints azokra, akik eltalálták:", "Tap everyone who got it:"))
                    PlayerChips(view.players.filter { it.id != entry.author }, view.right) {
                        play.send(WritingAction.Toggle(it))
                    }
                    BigButton(play.t("Következő", "Next"), onClick = { play.send(WritingAction.Next) })
                }
            }
        }
    }
}

@Composable
internal fun WouldYouRatherScreen(play: Play<RatherAction, RatherState>) {
    val view = play.view
    val card = view.card ?: return

    GameFrame(play = play, title = "${view.round}/${view.totalRounds}", end = RatherAction.End) {
        when (view.phase) {
            RatherPhase.PASS -> HandOver(view.players[view.voter]) { play.send(RatherAction.Start) }

            RatherPhase.CHOOSE -> {
                val voter = view.players[view.voter]
                val options = card.text[voter.language].split('|')
                Headline(voter.t("Ezt vagy azt?", "Would you rather?"))
                BigButton(options[0], onClick = { play.send(RatherAction.Choose(true)) })
                BigButton(options[1], onClick = { play.send(RatherAction.Choose(false)) })
                BadCardButton(card.text, voter.language)
            }

            RatherPhase.RESULT -> {
                val options = (0..1).map { side ->
                    shared(view.players, play.language) { card.text[it].split('|')[side] }
                }
                BadCardButton(card.text, play.language)
                listOf(true to view.first, false to view.second).forEach { (first, count) ->
                    SectionCard {
                        Text(options[if (first) 0 else 1], style = MaterialTheme.typography.titleLarge)
                        val names = view.players.filter { view.votes[it.id] == first }.joinToString { it.name }
                        Text(if (view.anonymous) "$count" else "$count · $names")
                    }
                }
                Note(play.t("A kisebbség fizet, vagy megvédi a döntését.", "The minority pays, or defends it."))
                BigButton(play.t("Következő", "Next"), onClick = { play.send(RatherAction.Next) })
            }
        }
    }
}
