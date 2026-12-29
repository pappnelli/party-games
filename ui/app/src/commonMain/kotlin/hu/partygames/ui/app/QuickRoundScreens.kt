package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.games.quick.CategoriesAction
import hu.partygames.games.quick.CategoriesPhase
import hu.partygames.games.quick.CategoriesState
import hu.partygames.games.quick.HeadsUpAction
import hu.partygames.games.quick.HeadsUpPhase
import hu.partygames.games.quick.HeadsUpState
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.ChipRow
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.LocalSmallRing
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.Radii
import hu.partygames.ui.designsystem.SecondaryButton as PartySecondaryButton
import hu.partygames.ui.designsystem.Shout
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink
import hu.partygames.ui.designsystem.WholeWords
import kotlin.math.abs

@Composable
internal fun CategoriesScreen(play: Play<CategoriesAction, CategoriesState>) {
    val view = play.view
    val topic = view.topic ?: return
    val round = "${view.round}/${view.totalRounds}"
    val turn = view.round to view.turn
    var started by remember(turn) { mutableStateOf(view.seconds == 0) }
    var over by remember(turn) { mutableStateOf(false) }

    GameFrame(
        play = play,
        title = gameName(play.language, round),
        end = CategoriesAction.End,
        heading = quickHeading(round),
        moment = round,
        actions = { CategoriesButtons(play, started) { started = true } },
    ) {
        DeckCard(view.players, play.language, play.t("Téma", "Topic")) { topic.text[it] }
        when (view.phase) {
            CategoriesPhase.READY -> BigName(play.t("kezd", "starts"), view.current.name, view.current.light)

            CategoriesPhase.PLAYING -> {
                BigName(play.t("most", "now"), view.current.name, view.current.light)
                if (over) {
                    Shout("alarm", play.t("Lejárt az idő! Mondta?", "Time is up! Did they say one?"), Accents.yellow)
                } else if (view.seconds > 0 && started) {
                    Countdown(view.seconds, turn, ring = true) { over = true }
                }
                Caption(play.t("Még játékban", "Still in"))
                ChipRow {
                    view.players.forEach { player ->
                        Chip(
                            player.name,
                            onClick = null,
                            selected = player.id == view.current.id,
                            enabled = view.alive.any { it.id == player.id },
                        )
                    }
                }
            }

            CategoriesPhase.ROUND_OVER -> {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    PartyIcon("trophy", grad = IconGrad.GOLD, size = 80.dp, glow = true)
                }
                BigName(play.t("a kört nyerte", "round winner"), view.current.name, view.current.light)
            }
        }
    }
}

@Composable
private fun CategoriesButtons(play: Play<CategoriesAction, CategoriesState>, started: Boolean, onStart: () -> Unit) {
    if (play.view.phase == CategoriesPhase.PLAYING && !started) {
        BigButton(play.t("Indul az idő", "Start the clock"), onClick = onStart)
        return
    }
    when (play.view.phase) {
        CategoriesPhase.READY -> BigButton(
            play.t("Indulhat", "Go"),
            onClick = { play.send(CategoriesAction.Start) },
        )

        CategoriesPhase.PLAYING -> {
            BigButton(
                play.t("Mondta", "Said one"),
                onClick = { play.send(CategoriesAction.Said) },
                icon = "check-circle",
            )
            PartySecondaryButton(
                play.t("Elakadt vagy ismételt", "Stuck or repeated"),
                { play.send(CategoriesAction.Out) },
                icon = "x-circle",
            )
        }

        CategoriesPhase.ROUND_OVER -> BigButton(
            play.t("Következő téma", "Next topic"),
            onClick = { play.send(CategoriesAction.Next) },
        )
    }
}

@Composable
internal fun HeadsUpScreen(play: Play<HeadsUpAction, HeadsUpState>) {
    val view = play.view
    val word = view.word ?: return
    val platform = LocalPlatform.current
    val send = rememberUpdatedState(play.send)
    DisposableEffect(Unit) {
        platform.forceLandscape(true)
        onDispose { platform.forceLandscape(false) }
    }
    if (view.phase == HeadsUpPhase.PLAYING) {
        LaunchedEffect(view.turn) {
            // Tilt down = got it, tilt up = pass; the phone must come back upright in between.
            var armed = false
            platform.tilt.collect { z ->
                if (abs(z) < UPRIGHT) {
                    armed = true
                } else if (armed && abs(z) > TILTED) {
                    armed = false
                    platform.tick()
                    send.value(if (z < 0) HeadsUpAction.Correct else HeadsUpAction.Pass)
                }
            }
        }
    }
    val language = view.guesser.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val playing = view.phase == HeadsUpPhase.PLAYING
    val leave = LocalLeave.current

    // While playing, the word needs the whole of a phone held sideways, so the header goes.
    GameFrame(
        play = play,
        title = if (playing) "" else gameName(play.language, view.guesser.name),
        end = HeadsUpAction.End,
        heading = quickHeading(view.guesser.name),
        moment = view.guesser.name,
        actions = {
            when (view.phase) {
                HeadsUpPhase.READY -> BigButton(
                    t("Indulhat", "Go"),
                    onClick = { play.send(HeadsUpAction.Start) },
                )

                HeadsUpPhase.SUMMARY -> BigButton(
                    t("Következő játékos", "Next player"),
                    onClick = { play.send(HeadsUpAction.Next) },
                )

                // Without the header this is the only way out.
                HeadsUpPhase.PLAYING -> TextLink(t("Játék vége", "End game"), { leave.asked = true }, icon = "x-circle")
            }
        },
    ) {
        when (view.phase) {
            HeadsUpPhase.READY -> {
                BigName(t("most te jössz", "your turn"), view.guesser.name, view.guesser.light)
                BodyText(
                    t(
                        "Tedd a telefont a homlokodra, kijelzővel kifelé. Dönts előre, ha talált, hátra a passzhoz.",
                        "Hold the phone on your forehead, screen out. Tilt down when you got it, up to pass.",
                    ),
                    Modifier.fillMaxWidth(),
                    TextAlign.Center,
                )
            }

            HeadsUpPhase.PLAYING -> Sideways(
                { Word(play, language) { word.text[it] } },
                {
                    Countdown(view.seconds, view.turn, ring = true) { play.send(HeadsUpAction.TimeUp) }
                    BigButton(
                        t("Talált (${view.guessed})", "Got it (${view.guessed})"),
                        onClick = {
                            platform.cue(Cue.SUCCESS)
                            play.send(HeadsUpAction.Correct)
                        },
                        icon = "check-circle",
                    )
                    PartySecondaryButton(t("Passz", "Pass"), { play.send(HeadsUpAction.Pass) })
                },
            )

            HeadsUpPhase.SUMMARY -> BigName(t("kitalált szavak", "words guessed"), "${view.guessed}")
        }
    }
}

/** Two columns on a wide screen, one below the other on a tall one. */
@Composable
private fun Sideways(word: @Composable () -> Unit, controls: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth < WIDE) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
                word()
                controls()
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.section),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) { word() }
                CompositionLocalProvider(LocalSmallRing provides true) {
                    Column(
                        Modifier.width(230.dp),
                        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
                        content = controls,
                    )
                }
            }
        }
    }
}

/** The word on the forehead, in every language at the table. */
@Composable
private fun Word(play: Play<HeadsUpAction, HeadsUpState>, language: Language, text: (Language) -> String) {
    val type = LocalPartyType.current
    Column(
        Modifier.fillMaxWidth().background(Palette.orange.copy(alpha = 0.08f), Radii.large)
            .border(2.dp, Palette.orange.copy(alpha = 0.6f), Radii.large).padding(Spacing.section),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Caption(play.t("billentsd előre: talált · hátra: passz", "tilt down: got it · up: pass"), Palette.orange)
        val shown = text(language).uppercase()
        // A long word starts smaller: shrinking alone stops at half size.
        val size = if (shown.split(' ').any { it.length > LONG_WORD }) LONG_SIZE else WORD_SIZE
        val big = type.displayL.copy(fontSize = size.sp, lineHeight = (size + 6).sp, brush = Accents.orange.brush)
        WholeWords(shown, big)
        otherLanguages(play.view.players, language).map(text).distinct().forEach {
            Text(it, style = type.subtitle.copy(fontSize = 28.sp), color = Palette.blush)
        }
    }
}

private val WIDE = 500.dp
private const val WORD_SIZE = 64
private const val LONG_SIZE = 40
private const val LONG_WORD = 9
private const val UPRIGHT = 4f
private const val TILTED = 7f
