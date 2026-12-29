package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import hu.partygames.core.content.LocalizedText
import hu.partygames.games.writing.WritingAction
import hu.partygames.games.writing.WritingPhase
import hu.partygames.games.writing.WritingState
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.AnswerLine
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Field
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.SectionTitle

private const val LONGEST = 120

/** @param fields labels of the lines to type; with several lines the last one is the lie. */
@Composable
internal fun WritingScreen(play: Play<WritingAction, WritingState>, fields: List<LocalizedText>) {
    val view = play.view
    val typed = remember(view.writer, view.writing) { mutableStateListOf(*Array(fields.size) { "" }) }
    val count = if (view.phase == WritingPhase.WRITE) {
        "${view.writer + 1}/${view.players.size}"
    } else {
        "${view.index + 1}/${view.order.size}"
    }
    val (subtitle, tag) = when (view.phase) {
        WritingPhase.WRITE -> play.t("írás", "writing") to "write"
        WritingPhase.GUESS -> play.t("tippelés", "guessing") to "who?"
        WritingPhase.REVEAL -> play.t("felfedés", "reveal") to "aha!"
    }

    GameFrame(
        play = play,
        title = gameName(play.language, subtitle),
        end = WritingAction.End,
        heading = deckHeading(subtitle, count),
        moment = "writing",
        actions = { WritingButtons(play, typed) },
    ) {
        when (view.phase) {
            WritingPhase.WRITE -> {
                val writer = view.players[view.writer]
                if (view.writing) {
                    Writing(play, fields, typed)
                } else {
                    HandOver(writer) { play.send(WritingAction.Start) }
                }
            }

            WritingPhase.GUESS, WritingPhase.REVEAL -> Guessing(play, fields.size)
        }
    }
}

@Composable
private fun Writing(
    play: Play<WritingAction, WritingState>,
    fields: List<LocalizedText>,
    typed: SnapshotStateList<String>,
) {
    val view = play.view
    val writer = view.players[view.writer]
    OnlyFor(writer)
    view.prompt?.let { prompt ->
        val kicker = if (fields.size > 1) {
            writer.t("Ötletnek, nem kötelező", "An idea, if you like")
        } else {
            writer.t("Kérdés", "Question")
        }
        DeckCard(listOf(writer), writer.language, kicker) {
            prompt.text[it]
        }
    }
    fields.forEachIndexed { index, label ->
        Field(
            typed[index],
            // A new line has no use here, and after one the browser deleted two letters at a time.
            { typed[index] = it.replace("\n", "").take(LONGEST) },
            modifier = Modifier.onPreviewKeyEvent { it.key == Key.Enter || it.key == Key.NumPadEnter },
            label = label[writer.language],
            hint = if (fields.size == 1) {
                "${typed[index].length}/$LONGEST · ${writer.t("senki sem látja, ki írta", "nobody sees who wrote it")}"
            } else {
                null
            },
            singleLine = false,
            low = fields.size > 1,
        )
    }
}

/** What was written, first without and then with its writer or its lie. */
@Composable
private fun Guessing(play: Play<WritingAction, WritingState>, lines: Int) {
    val view = play.view
    val entry = view.entry ?: return
    val revealed = view.phase == WritingPhase.REVEAL
    val author = view.author?.name.orEmpty()
    if (lines > 1) {
        BigName(play.t("mondatai", "statements by"), author)
        view.lineOrder.forEachIndexed { number, line ->
            val lie = revealed && line == lines - 1
            AnswerLine(number + 1, entry.lines[line], if (lie) play.t("kamu", "lie") else null)
        }
    } else {
        SectionCard(accent = Accents.teal.glow) {
            Caption(play.t("valaki ezt írta", "somebody wrote"))
            view.lineOrder.forEach { Headline("„${entry.lines[it]}”") }
        }
        if (revealed) BigName(play.t("írta", "written by"), author)
    }
    if (revealed) {
        SectionTitle(play.t("Koppints azokra, akik eltalálták:", "Tap everyone who got it:"))
        PlayerChips(view.players.filter { it.id != entry.author }, view.right) {
            play.send(WritingAction.Toggle(it))
        }
    } else {
        Centered(
            if (lines > 1) {
                play.t("Melyik a kamu? Tippeljetek, aztán fedjük fel!", "Which one is the lie? Guess!")
            } else {
                play.t("Ki írhatta? Tippeljetek, aztán fedjük fel!", "Who wrote it? Guess!")
            },
        )
    }
}

@Composable
private fun WritingButtons(play: Play<WritingAction, WritingState>, typed: List<String>) {
    val view = play.view
    when (view.phase) {
        WritingPhase.WRITE -> if (view.writing) {
            BigButton(
                view.players[view.writer].t("Kész, elrejtem", "Done, hide it"),
                onClick = { play.send(WritingAction.Submit(typed.toList())) },
                enabled = typed.all { it.isNotBlank() },
                icon = "eye-slash",
            )
        }

        WritingPhase.GUESS -> BigButton(
            play.t("Fedd fel", "Reveal"),
            onClick = { play.send(WritingAction.Reveal) },
            icon = "eye",
        )

        WritingPhase.REVEAL -> BigButton(
            play.t("Következő", "Next"),
            onClick = { play.send(WritingAction.Next) },
        )
    }
}
