package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import hu.partygames.games.quick.BombAction
import hu.partygames.games.quick.BombPhase
import hu.partygames.games.quick.BombRules
import hu.partygames.games.quick.BombState
import hu.partygames.games.quick.FiveAction
import hu.partygames.games.quick.FivePhase
import hu.partygames.games.quick.FiveState
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BigTitle
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.CountdownRing
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Orb
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.SecondaryButton as PartySecondaryButton
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.WholeWords
import kotlinx.coroutines.delay

/** The header of a quick game: its name says it all. */
internal fun quickHeading(count: String) = deckHeading(null, count)

/** A name set large, with that person's own light behind it, under a few words. */
@Composable
internal fun BigName(caption: String, name: String, light: Color = Palette.pink) {
    Column(Modifier.fillMaxWidth()) {
        BodyText(caption.replaceFirstChar { it.uppercase() })
        BigTitle(name, NAME_SIZE, light)
    }
}

private const val NAME_SIZE = 72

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
        heading = quickHeading(round).copy(scene = if (boom) Explosion else Sparkler),
        moment = round,
        actions = {
            when (view.phase) {
                BombPhase.READY ->
                    BigButton(play.t("Gyújtsd meg!", "Light the fuse!"), onClick = { play.send(BombAction.Light) })

                BombPhase.TICKING ->
                    BigButton(play.t("Mondtam, passzolom!", "Done, pass it on!"), onClick = {
                        play.send(BombAction.Pass)
                    })

                BombPhase.BOOM ->
                    BigButton(play.t("Következő kör", "Next round"), onClick = { play.send(BombAction.Next) })
            }
        },
    ) {
        val syllable = view.mode == BombRules.SYLLABLE
        when (view.phase) {
            BombPhase.READY -> {
                BigName(play.t("kezd:", "starts:"), view.holder.name, view.holder.light)
                BodyText(
                    if (syllable) {
                        play.t(
                            "Mondj egy szót, amiben benne van a szótag, és add tovább!",
                            "Say a word containing the syllable and pass it on!",
                        )
                    } else {
                        play.t("Mondj egyet a témában, és add tovább!", "Name one in the category and pass it on!")
                    },
                )
            }

            BombPhase.TICKING -> {
                val task = if (syllable) {
                    play.t("Mondj egy szót, amiben benne van:", "Say a word containing:")
                } else {
                    play.t("Mondj ilyet, és add tovább!", "Name one and pass it on!")
                }
                DeckCard(view.players, view.holder.language, task) { prompt.text[it] }
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                    Caption(play.t("Nála ketyeg", "Ticking at"))
                    PlayerChips(view.players, setOf(view.holder.id), onClick = null)
                }
            }

            BombPhase.BOOM -> Boom(play)
        }
    }
}

private val Sparkler = playScene("bomb").copy(others = emptyList(), zoom = 3f, centre = 220.dp)
private val Explosion = Sparkler.copy(zoom = 4.2f, centre = 270.dp)

@Composable
private fun Boom(play: Play<BombAction, BombState>) {
    val holder = play.view.holder
    val type = LocalPartyType.current
    BigTitle(play.t("Bumm!", "Boom!"), 92, Palette.coral)
    Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
        Orb(holder.name, holder.light, size = 72.dp)
        Column {
            BodyText(play.t("Nála robbant", "It blew up on"))
            WholeWords(holder.name, type.titleL.copy(color = Palette.tx), align = TextAlign.Start)
        }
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
        heading = quickHeading(round),
        moment = view.current.name,
        actions = {
            if (ready) {
                BigButton(
                    play.t("Mutasd és indítsd", "Show and start"),
                    onClick = { play.send(FiveAction.Start) },
                    icon = "timer",
                )
            } else {
                JudgeButtons(play, play.t("Sikerült", "Made it"), play.t("Nem sikerült", "Failed"))
            }
        },
    ) {
        if (ready) {
            BigName(play.t("most te jössz", "your turn"), view.current.name, view.current.light)
            CountdownRing("${view.seconds}", 1f)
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
        Countdown(view.seconds, view.turn, ring = true) { play.send(FiveAction.TimeUp) }
    } else {
        CountdownRing("0", 1f)
        val style = LocalPartyType.current.displayM.copy(color = Palette.tx)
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
    BigButton(yes, onClick = { judge(true) }, icon = "check-circle")
    PartySecondaryButton(no, { judge(false) }, icon = "x-circle")
}
