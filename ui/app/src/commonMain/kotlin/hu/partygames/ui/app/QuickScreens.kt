package hu.partygames.ui.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.partygames.games.quick.BombAction
import hu.partygames.games.quick.BombPhase
import hu.partygames.games.quick.BombRules
import hu.partygames.games.quick.BombState
import hu.partygames.games.quick.FiveAction
import hu.partygames.games.quick.FivePhase
import hu.partygames.games.quick.FiveState
import hu.partygames.ui.designsystem.Accent
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.CountdownRing
import hu.partygames.ui.designsystem.Fuse
import hu.partygames.ui.designsystem.Gradients
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.NeonWord
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.SecondaryButton as PartySecondaryButton
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.WholeWords
import kotlinx.coroutines.delay

/** The header of a quick or musical game. */
internal fun <A : Any, V : Any> Play<A, V>.quickHeading(tag: String, count: String) =
    deckHeading(t("gyors és passzold", "quick and pass"), tag, count)

/** A name set large in the family's colour, under a small caption. */
@Composable
internal fun BigName(caption: String, name: String, accent: Accent = Accents.orange) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // Brighter than other captions: it lies on the coloured fog at the top of the screen.
        Caption(caption, Palette.tx2)
        WholeWords(name, LocalPartyType.current.displayL.copy(brush = accent.brush))
    }
}

/** The fuse is hidden, so what is drawn of it never moves: it must not tell when the bang comes. */
internal const val FUSE_SHOWN = 0.64f

@Composable
internal fun BombScreen(play: Play<BombAction, BombState>) {
    val view = play.view
    val prompt = view.prompt ?: return
    val platform = LocalPlatform.current
    val send = rememberUpdatedState(play.send)
    if (view.phase == BombPhase.TICKING) {
        // The ticking speeds up as the hidden fuse burns down.
        LaunchedEffect(view.round) {
            var left = view.fuseMillis
            while (left > 0) {
                platform.tick()
                val pause = minOf(left, 200 + 800 * left / view.fuseMillis)
                delay(pause)
                left -= pause
            }
            platform.alarm()
            send.value(BombAction.Explode)
        }
    }

    val round = "${view.round}/${view.totalRounds}"
    val boom = view.phase == BombPhase.BOOM
    GameFrame(
        play = play,
        title = gameName(play.language, round),
        end = BombAction.End,
        heading = play.quickHeading(if (boom) "boom!" else "tick", round),
        moment = round,
        actions = {
            when (view.phase) {
                BombPhase.READY -> BigButton(
                    play.t("Gyújtsd meg!", "Light the fuse!"),
                    onClick = { play.send(BombAction.Light) },
                    accent = Accents.orange,
                    icon = "fire",
                )

                BombPhase.TICKING -> BigButton(
                    play.t("Mondtam, passzolom!", "Done, pass it on!"),
                    onClick = { play.send(BombAction.Pass) },
                    accent = Accents.orange,
                )

                BombPhase.BOOM -> BigButton(
                    play.t("Következő", "Next"),
                    onClick = { play.send(BombAction.Next) },
                    accent = Accents.orange,
                )
            }
        },
    ) {
        if (boom) {
            Boom(play)
        } else {
            val task = if (view.mode == BombRules.SYLLABLE) {
                play.t("Mondj egy szót, amiben benne van:", "Say a word containing:")
            } else {
                play.t("Mondj egyet a témában, és add tovább!", "Name one in the category and pass it on!")
            }
            BodyText(task, Modifier.fillMaxWidth(), TextAlign.Center)
            if (view.phase == BombPhase.TICKING) {
                DeckCard(view.players, view.holder.language, play.t("Téma", "Category"), accent = Accents.orange) {
                    prompt.text[it]
                }
                BigName(play.t("most nála van", "holding it now"), view.holder.name)
                Fuse(FUSE_SHOWN)
                Caption(play.t("egyre gyorsabb…", "faster and faster…"), Palette.orange)
            } else {
                BigName(play.t("kezd", "starts"), view.holder.name)
            }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                PartyIcon("bomb", grad = IconGrad.ORANGE, size = 110.dp, glow = true)
            }
        }
    }
}

@Composable
private fun Boom(play: Play<BombAction, BombState>) {
    val type = LocalPartyType.current
    Column(
        Modifier.fillMaxWidth().padding(top = Spacing.block),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PartyIcon("fire", grad = IconGrad.YELLOW, size = 120.dp, glow = true)
        Text("BUMM!", style = type.displayL.copy(fontSize = 70.sp, lineHeight = 76.sp, brush = Accents.orange.brush))
        Text(
            play.t("nála robbant:", "it blew up on:"),
            style = type.subtitle.copy(fontSize = 26.sp),
            color = Palette.blush,
        )
        NeonWord(play.view.holder.name, Palette.orange, 56)
    }
}

@Composable
internal fun FiveSecondsScreen(play: Play<FiveAction, FiveState>) {
    val view = play.view
    val prompt = view.prompt ?: return
    val language = view.current.language
    val ready = view.phase == FivePhase.READY
    val round = "${view.turn + 1}/${view.totalTurns}"

    GameFrame(
        play = play,
        title = gameName(play.language, view.current.name),
        end = FiveAction.End,
        heading = play.quickHeading("${view.seconds} sec", round),
        moment = view.current.name,
        actions = {
            if (ready) {
                BigButton(
                    play.t("Mutasd és indítsd", "Show and start"),
                    onClick = { play.send(FiveAction.Start) },
                    accent = Accents.orange,
                    icon = "timer",
                )
            } else {
                JudgeButtons(play, play.t("Sikerült", "Made it"), play.t("Nem sikerült", "Failed"))
            }
        },
    ) {
        if (ready) {
            BigName(play.t("most te jössz", "your turn"), view.current.name)
            CountdownRing("${view.seconds}", 1f, accent = Accents.orange)
            BodyText(
                play.t("A feladat indításkor jelenik meg.", "The task appears when you start."),
                Modifier.fillMaxWidth(),
                TextAlign.Center,
            )
        } else {
            DeckCard(
                view.players,
                language,
                play.t("Mondj hármat", "Name three"),
                view.current.name,
                Accents.orange,
            ) { prompt.text[it] }
            TimeOrUp(play)
            BodyText(play.t("A többiek döntenek:", "The others decide:"), Modifier.fillMaxWidth(), TextAlign.Center)
        }
    }
}

/** The running clock of a turn, or the word that it has run out. */
@Composable
internal fun TimeOrUp(play: Play<FiveAction, FiveState>) {
    val view = play.view
    if (view.phase == FivePhase.RUNNING) {
        Countdown(view.seconds, view.turn, ring = Accents.orange) { play.send(FiveAction.TimeUp) }
    } else {
        CountdownRing("0", 1f, accent = Accents.orange)
        val style = LocalPartyType.current.displayM.copy(brush = Gradients.title)
        WholeWords(play.t("Lejárt az idő!", "Time is up!"), style)
    }
}

/** The others' verdict on a turn. */
@Composable
internal fun JudgeButtons(play: Play<FiveAction, FiveState>, yes: String, no: String) {
    val platform = LocalPlatform.current
    fun judge(made: Boolean) {
        platform.cue(if (made) Cue.SUCCESS else Cue.FAIL)
        play.send(FiveAction.Judge(made))
    }
    BigButton(yes, onClick = { judge(true) }, accent = Accents.green, icon = "check-circle")
    PartySecondaryButton(no, { judge(false) }, accent = Accents.orange, icon = "x-circle")
}
