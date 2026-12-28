package hu.partygames.ui.app

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import hu.partygames.games.quick.FiveAction
import hu.partygames.games.quick.FivePhase
import hu.partygames.games.quick.FiveState
import hu.partygames.games.quick.RiddleAction
import hu.partygames.games.quick.RiddlePhase
import hu.partygames.games.quick.RiddleState
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.ChipRow
import hu.partygames.ui.designsystem.Rebus
import hu.partygames.ui.designsystem.SectionTitle
import hu.partygames.ui.designsystem.TextLink
import hu.partygames.ui.designsystem.Wave
import hu.partygames.ui.designsystem.iconNames

@Composable
internal fun SongScreen(play: Play<FiveAction, FiveState>) {
    val view = play.view
    val word = view.prompt ?: return
    val ready = view.phase == FivePhase.READY

    GameFrame(
        play = play,
        title = gameName(play.language, view.current.name),
        end = FiveAction.End,
        heading = deckHeading(play.t("zene", "music"), "sing!", "${view.turn + 1}/${view.totalTurns}"),
        moment = view.current.name,
        actions = {
            if (ready) {
                BigButton(
                    play.t("Mutasd a szót", "Show the word"),
                    onClick = { play.send(FiveAction.Start) },
                    accent = Accents.orange,
                    icon = "microphone-stage",
                )
            } else if (view.race) {
                TextLink(play.t("Senki", "Nobody"), { play.send(FiveAction.Win(null)) }, icon = "x-circle")
            } else {
                JudgeButtons(play, play.t("Elénekelte", "Sang it"), play.t("Nem ment", "Failed"))
            }
        },
    ) {
        if (!view.race) BigName(play.t("most te jössz", "your turn"), view.current.name)
        if (ready) {
            BodyText(
                play.t(
                    "Énekelj el egy dalrészletet, amiben benne van a szó!",
                    "Sing a line from a song that has the word in it!",
                ),
                Modifier.fillMaxWidth(),
                TextAlign.Center,
            )
            Wave()
        } else {
            DeckCard(view.players, view.current.language, play.t("A szó", "The word"), accent = Accents.orange) {
                word.text[it]
            }
            TimeOrUp(play)
            if (view.race) Winners(play)
        }
    }
}

/** In a race the first one singing is tapped, even before the time is up. */
@Composable
private fun Winners(play: Play<FiveAction, FiveState>) {
    val platform = LocalPlatform.current
    BodyText(play.t("Ki énekelt először?", "Who sang first?"), Modifier.fillMaxWidth(), TextAlign.Center)
    ChipRow {
        play.view.players.forEach { player ->
            Chip(player.name, {
                platform.cue(Cue.SUCCESS)
                play.send(FiveAction.Win(player.id))
            })
        }
    }
}

/** Humming (with a performer) and picture puzzles ("crown paw-print|The Lion King"). */
@Composable
internal fun RiddleScreen(play: Play<RiddleAction, RiddleState>) {
    val view = play.view
    view.card ?: return
    val count = "${view.turn + 1}/${view.totalTurns}"
    val solving = view.phase == RiddlePhase.SOLVE
    val heading = if (view.hasPerformer) {
        deckHeading(play.t("dúdolás", "humming"), "hum", count)
    } else {
        val what = if (solving) play.t("megoldás", "answer") else play.t("rejtvény", "puzzle")
        deckHeading(what, if (solving) "solved" else "riddle", count)
    }

    GameFrame(
        play = play,
        title = gameName(play.language, count),
        end = RiddleAction.End,
        heading = heading,
        moment = count,
        actions = { RiddleButtons(play) },
        aside = {
            if (solving) {
                TextLink(play.t("Senki", "Nobody"), { play.send(RiddleAction.Solved(null)) }, icon = "x-circle")
            }
        },
    ) {
        when (view.phase) {
            RiddlePhase.PASS -> HandOver(view.performer) { play.send(RiddleAction.Show) }
            RiddlePhase.SHOW -> Shown(play)
            RiddlePhase.SOLVE -> Solved(play)
        }
    }
}

@Composable
private fun RiddleButtons(play: Play<RiddleAction, RiddleState>) {
    val view = play.view
    if (view.phase != RiddlePhase.SHOW) return
    val text = if (view.hasPerformer) {
        view.performer.t("Kész, ki találta ki?", "Done, who got it?")
    } else {
        play.t("Mutasd a megoldást", "Show the answer")
    }
    BigButton(text, onClick = { play.send(RiddleAction.Solve) }, accent = Accents.orange, icon = "eye")
}

/** What the performer hums, or the puzzle everyone sees. */
@Composable
private fun Shown(play: Play<RiddleAction, RiddleState>) {
    val view = play.view
    val card = view.card ?: return
    val performer = view.performer
    if (view.hasPerformer) {
        BodyText(
            performer.t("Dúdold el, szöveg nélkül!", "Hum it, no words!"),
            Modifier.fillMaxWidth(),
            TextAlign.Center,
        )
        val only = performer.t("csak te látod", "only you see this")
        DeckCard(listOf(performer), performer.language, performer.t("A dal", "The song"), only, Accents.orange) {
            card.text[it]
        }
        Wave()
    } else {
        Puzzle(card.text[play.language].substringBefore('|'), play, small = false)
        BadCardButton(card.text, play.language)
        BodyText(
            play.t("Aki elsőként kiáltja a címet, nyer.", "First to shout the title wins."),
            Modifier.fillMaxWidth(),
            TextAlign.Center,
        )
    }
}

@Composable
private fun Solved(play: Play<RiddleAction, RiddleState>) {
    val view = play.view
    val card = view.card ?: return
    // Some sayings have a different puzzle per language; their answers do not translate.
    val puzzle = card.text[play.language].substringBefore('|')
    if (!view.hasPerformer) Puzzle(puzzle, play, small = true)
    val same = view.players.filter { view.hasPerformer || card.text[it.language].substringBefore('|') == puzzle }
    DeckCard(same, play.language, play.t("Megoldás", "Answer"), accent = Accents.orange, card = card.text) {
        card.text[it].substringAfter('|')
    }
    SectionTitle(play.t("Ki találta ki először?", "Who got it first?"))
    val guessers = if (view.hasPerformer) view.players - view.performer else view.players
    PlayerChips(guessers, emptySet()) { play.send(RiddleAction.Solved(it)) }
}

/** Icons where the card names them; what a player typed stays as typed. */
@Composable
private fun Puzzle(puzzle: String, play: Play<RiddleAction, RiddleState>, small: Boolean) {
    val icons = iconNames(puzzle)
    if (icons == null) {
        Headline(puzzle)
    } else {
        Caption("${icons.size} ${play.t("jel", "signs")}")
        Rebus(icons, small)
    }
}
