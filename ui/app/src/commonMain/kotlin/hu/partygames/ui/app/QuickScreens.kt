package hu.partygames.ui.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import hu.partygames.core.content.LocalizedText
import hu.partygames.games.quick.BombAction
import hu.partygames.games.quick.BombPhase
import hu.partygames.games.quick.BombRules
import hu.partygames.games.quick.BombState
import hu.partygames.games.quick.CategoriesAction
import hu.partygames.games.quick.CategoriesPhase
import hu.partygames.games.quick.CategoriesState
import hu.partygames.games.quick.FiveAction
import hu.partygames.games.quick.FivePhase
import hu.partygames.games.quick.FiveState
import hu.partygames.games.quick.HeadsUpAction
import hu.partygames.games.quick.HeadsUpPhase
import hu.partygames.games.quick.HeadsUpState
import hu.partygames.ui.designsystem.BigButton
import kotlin.math.abs
import kotlinx.coroutines.delay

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

    GameFrame(play = play, title = "💣 ${view.round}/${view.totalRounds}", end = BombAction.End) {
        if (view.phase != BombPhase.BOOM) {
            Note(
                if (view.mode == BombRules.SYLLABLE) {
                    play.t("Mondj egy szót, amiben benne van:", "Say a word containing:")
                } else {
                    play.t("Mondj valamit ebben a témában:", "Name something in this category:")
                },
            )
        }
        when (view.phase) {
            BombPhase.READY -> {
                Headline("❓")
                Text("${play.t("Kezd", "Starts")}: ${view.holder.name}", style = MaterialTheme.typography.titleLarge)
                BigButton(play.t("Gyújtsd meg!", "Light the fuse!"), onClick = { play.send(BombAction.Light) })
            }

            BombPhase.TICKING -> {
                BilingualCard(view.players, view.holder.language, prompt.text) { prompt.text[it] }
                Headline(view.holder.name)
                BigButton(play.t("Mondtam, passzolom! ➡", "Done, pass it on! ➡"), onClick = {
                    play.send(BombAction.Pass)
                })
            }

            BombPhase.BOOM -> {
                Headline("💥 BUMM!")
                Headline(view.holder.name)
                BigButton(play.t("Következő", "Next"), onClick = { play.send(BombAction.Next) })
            }
        }
    }
}

@Composable
internal fun FiveSecondsScreen(play: Play<FiveAction, FiveState>) {
    val view = play.view
    val prompt = view.prompt ?: return
    val language = view.current.language

    GameFrame(play = play, title = view.current.name, end = FiveAction.End) {
        if (view.phase == FivePhase.READY) {
            Headline("⏱ ${view.seconds}")
            Note(play.t("A feladat indításkor jelenik meg.", "The task appears when you start."))
            BigButton(play.t("Mutasd és indítsd", "Show and start"), onClick = { play.send(FiveAction.Start) })
            return@GameFrame
        }
        BilingualCard(view.players, language, prompt.text) { prompt.text[it] }
        if (view.phase == FivePhase.RUNNING) {
            Countdown(view.seconds, view.turn) { play.send(FiveAction.TimeUp) }
        } else {
            Headline(play.t("Lejárt az idő!", "Time is up!"))
        }
        Note(play.t("A többiek döntenek:", "The others decide:"))
        BigButton(play.t("Sikerült ✔", "Made it ✔"), onClick = { play.send(FiveAction.Judge(true)) })
        SecondaryButton(play.t("Nem sikerült ✖", "Failed ✖")) { play.send(FiveAction.Judge(false)) }
    }
}

@Composable
internal fun CategoriesScreen(play: Play<CategoriesAction, CategoriesState>) {
    val view = play.view
    val topic = view.topic ?: return

    GameFrame(play = play, title = "${view.round}/${view.totalRounds}", end = CategoriesAction.End) {
        BilingualCard(view.players, play.language, topic.text) { topic.text[it] }
        when (view.phase) {
            CategoriesPhase.READY -> {
                Text("${play.t("Kezd", "Starts")}: ${view.current.name}", style = MaterialTheme.typography.titleLarge)
                BigButton(play.t("Indulhat", "Go"), onClick = { play.send(CategoriesAction.Start) })
            }

            CategoriesPhase.PLAYING -> {
                Headline(view.current.name)
                if (view.seconds > 0) {
                    Countdown(view.seconds, view.round to view.turn) { play.send(CategoriesAction.Out) }
                }
                BigButton(play.t("Mondta ✔", "Said one ✔"), onClick = { play.send(CategoriesAction.Said) })
                SecondaryButton(play.t("Elakadt vagy ismételt ✖", "Stuck or repeated ✖")) {
                    play.send(CategoriesAction.Out)
                }
                Note("${play.t("Még játékban", "Still in")}: ${view.alive.joinToString { it.name }}")
            }

            CategoriesPhase.ROUND_OVER -> {
                Headline("🏆 ${view.current.name}")
                BigButton(play.t("Következő téma", "Next topic"), onClick = { play.send(CategoriesAction.Next) })
            }
        }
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

    GameFrame(play = play, title = view.guesser.name, end = HeadsUpAction.End) {
        when (view.phase) {
            HeadsUpPhase.READY -> {
                Note(
                    t(
                        "Tedd a telefont a homlokodra, kijelzővel kifelé. Dönts előre, ha talált, hátra a passzhoz.",
                        "Hold the phone on your forehead, screen out. Tilt down when you got it, up to pass.",
                    ),
                )
                BigButton(t("Indulhat", "Go"), onClick = { play.send(HeadsUpAction.Start) })
            }

            HeadsUpPhase.PLAYING -> {
                Headline(word.text[language])
                otherLanguages(view.players, language).forEach { Headline(word.text[it]) }
                Countdown(view.seconds, view.turn) { play.send(HeadsUpAction.TimeUp) }
                BigButton(t("Talált ✔ (${view.guessed})", "Got it ✔ (${view.guessed})"), onClick = {
                    play.send(HeadsUpAction.Correct)
                })
                SecondaryButton(t("Passz", "Pass")) { play.send(HeadsUpAction.Pass) }
            }

            HeadsUpPhase.SUMMARY -> {
                Headline("${view.guessed} ✔")
                BigButton(t("Következő játékos", "Next player"), onClick = { play.send(HeadsUpAction.Next) })
            }
        }
    }
}

private const val UPRIGHT = 4f
private const val TILTED = 7f
