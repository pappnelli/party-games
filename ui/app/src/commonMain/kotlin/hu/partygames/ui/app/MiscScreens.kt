package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import hu.partygames.core.model.Player
import hu.partygames.games.deck.FriendingAction
import hu.partygames.games.deck.FriendingState
import hu.partygames.games.quick.FastestAction
import hu.partygames.games.quick.FastestPhase
import hu.partygames.games.quick.FastestState
import hu.partygames.games.quick.FiveAction
import hu.partygames.games.quick.FivePhase
import hu.partygames.games.quick.FiveState
import hu.partygames.games.quick.RiddleAction
import hu.partygames.games.quick.RiddlePhase
import hu.partygames.games.quick.RiddleState
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.SectionCard
import kotlinx.coroutines.delay

@Composable
internal fun SongScreen(play: Play<FiveAction, FiveState>) {
    val view = play.view
    val word = view.prompt ?: return

    GameFrame(play = play, title = view.current.name, end = FiveAction.End) {
        if (view.phase == FivePhase.READY) {
            Note(
                play.t(
                    "Énekelj el egy dalrészletet, amiben benne van a szó!",
                    "Sing a line from a song that has the word in it!",
                ),
            )
            BigButton(play.t("Mutasd a szót", "Show the word"), onClick = { play.send(FiveAction.Start) })
            return@GameFrame
        }
        BilingualCard(view.players, view.current.language, word.text) { word.text[it] }
        if (view.phase == FivePhase.RUNNING) {
            Countdown(view.seconds, view.turn) { play.send(FiveAction.TimeUp) }
        } else {
            Headline(play.t("Lejárt az idő!", "Time is up!"))
        }
        BigButton(play.t("Elénekelte ✔", "Sang it ✔"), onClick = { play.send(FiveAction.Judge(true)) })
        SecondaryButton(play.t("Nem ment ✖", "Failed ✖")) { play.send(FiveAction.Judge(false)) }
    }
}

/** Humming (with a performer) and emoji puzzles ("🦁👑|The Lion King"). */
@Composable
internal fun RiddleScreen(play: Play<RiddleAction, RiddleState>) {
    val view = play.view
    val card = view.card ?: return
    val performer = view.performer

    GameFrame(play = play, title = "${view.turn + 1}/${view.totalTurns}", end = RiddleAction.End) {
        when (view.phase) {
            RiddlePhase.PASS -> HandOver(performer) { play.send(RiddleAction.Show) }

            RiddlePhase.SHOW -> if (view.hasPerformer) {
                Note(performer.t("Dúdold el, szöveg nélkül!", "Hum it, no words!"))
                BilingualCard(listOf(performer), performer.language, card.text) { card.text[it] }
                BigButton(performer.t("Kész, ki találta ki?", "Done, who got it?"), onClick = {
                    play.send(RiddleAction.Solve)
                })
            } else {
                Headline(card.text[play.language].substringBefore('|'))
                BadCardButton(card.text, play.language)
                BigButton(play.t("Mutasd a megoldást", "Show the answer"), onClick = {
                    play.send(RiddleAction.Solve)
                })
            }

            RiddlePhase.SOLVE -> {
                if (!view.hasPerformer) {
                    Headline(card.text[play.language].substringBefore('|'))
                    BadCardButton(card.text, play.language)
                }
                // Some sayings have a different puzzle per language; their answers do not translate.
                val puzzle = card.text[play.language].substringBefore('|')
                val same = view.players.filter {
                    view.hasPerformer || card.text[it.language].substringBefore('|') == puzzle
                }
                BilingualCard(same, play.language, card.text) { card.text[it].substringAfter('|') }
                Note(play.t("Ki találta ki először?", "Who got it first?"))
                val guessers = if (view.hasPerformer) view.players - performer else view.players
                PlayerChips(guessers, emptySet()) { play.send(RiddleAction.Solved(it)) }
                SecondaryButton(play.t("Senki", "Nobody")) { play.send(RiddleAction.Solved(null)) }
            }
        }
    }
}

private val Corners = listOf(Color(0xFFD6336C), Color(0xFF1C7ED6), Color(0xFF2F9E44), Color(0xFFE8590C))

@Composable
internal fun FastestHandScreen(play: Play<FastestAction, FastestState>) {
    val view = play.view
    val send by rememberUpdatedState(play.send)
    val platform = LocalPlatform.current
    if (view.phase == FastestPhase.WAIT) {
        LaunchedEffect(view.round) {
            delay(view.delayMillis)
            platform.tick()
            send(FastestAction.Go)
        }
    }

    @Composable
    fun Zone(player: Player, color: Color, modifier: Modifier) {
        Box(
            modifier.height(180.dp).clip(RoundedCornerShape(24.dp)).background(color)
                .pointerInput(player.id) {
                    awaitEachGesture {
                        awaitFirstDown()
                        send(FastestAction.Tap(player.id))
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            // A long name set large gets smaller rather than broken in two.
            val style = MaterialTheme.typography.headlineMedium
            BasicText(
                player.name,
                Modifier.padding(horizontal = 4.dp),
                style = style.copy(color = Color.White),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(maxFontSize = style.fontSize),
            )
        }
    }

    GameFrame(play = play, title = "⚡ ${view.round}/${view.totalRounds}", end = FastestAction.End) {
        Headline(
            when (view.phase) {
                FastestPhase.READY -> play.t("Ujjak készenlétben!", "Fingers ready!")

                FastestPhase.WAIT -> play.t("🔴 Várj…", "🔴 Wait…")

                FastestPhase.GO -> play.t("🟢 MOST!", "🟢 NOW!")

                FastestPhase.RESULT -> view.winner?.let { "🏆 ${it.name}" }
                    ?: play.t("✋ Korán: ${view.falseStart?.name}", "✋ Too early: ${view.falseStart?.name}")
            },
        )
        view.players.chunked(2).forEachIndexed { row, pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEachIndexed { column, player -> Zone(player, Corners[row * 2 + column], Modifier.weight(1f)) }
            }
        }
        if (view.phase == FastestPhase.READY) {
            BigButton(play.t("Indulhat", "Start"), onClick = { play.send(FastestAction.Arm) })
        }
        if (view.phase == FastestPhase.RESULT) {
            BigButton(play.t("Következő", "Next"), onClick = { play.send(FastestAction.Next) })
        }
    }
}

@Composable
internal fun SpeedFriendingScreen(play: Play<FriendingAction, FriendingState>) {
    val view = play.view
    val question = view.question ?: return

    GameFrame(play = play, title = "${view.round}/${view.totalRounds}", end = FriendingAction.End) {
        view.groups.forEach { group ->
            SectionCard {
                Text(group.joinToString(" 🤝 ") { it.name }, style = MaterialTheme.typography.titleLarge)
            }
        }
        BilingualCard(view.players, play.language, question.text) { question.text[it] }
        if (view.talking) {
            Countdown(view.seconds, view.round) {}
            BigButton(play.t("Új párok", "New pairs"), onClick = { play.send(FriendingAction.Next) })
        } else {
            BigButton(play.t("Üljetek össze, indul", "Sit together, start"), onClick = {
                play.send(FriendingAction.Start)
            })
        }
    }
}
