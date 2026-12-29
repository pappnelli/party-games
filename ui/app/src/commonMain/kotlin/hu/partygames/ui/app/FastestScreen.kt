package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.partygames.core.model.Language
import hu.partygames.core.model.Player
import hu.partygames.games.quick.FastestAction
import hu.partygames.games.quick.FastestPhase
import hu.partygames.games.quick.FastestState
import hu.partygames.games.quick.Stimulus
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Glow
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.NeonWord
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.Radii
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.glow
import kotlinx.coroutines.delay

/** At twice the letter size this is still 12 dp. */
private val SMALLEST_NAME = 6.sp

@Composable
internal fun FastestHandScreen(play: Play<FastestAction, FastestState>) {
    val view = play.view
    val send by rememberUpdatedState(play.send)
    val platform = LocalPlatform.current
    val pictures = view.signal?.pictures.orEmpty()
    if (view.phase == FastestPhase.WAIT || (view.phase == FastestPhase.GO && pictures.isNotEmpty())) {
        LaunchedEffect(view.round, view.step) {
            delay(view.delayMillis)
            platform.tick()
            send(FastestAction.Go)
        }
    }
    val round = "${view.round}/${view.totalRounds}"

    GameFrame(
        play = play,
        title = gameName(play.language, round),
        end = FastestAction.End,
        heading = quickHeading(round),
        moment = round,
        actions = {
            if (view.phase == FastestPhase.READY) {
                BigButton(play.t("Indulhat", "Start"), { send(FastestAction.Arm) })
            }
            if (view.phase == FastestPhase.RESULT) {
                BigButton(play.t("Következő", "Next"), { send(FastestAction.Next) })
            }
        },
    ) {
        Signal(play)
        view.players.chunked(2).forEachIndexed { row, pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) {
                pair.forEachIndexed { column, player ->
                    val color = Palette.zones[(row * 2 + column) % Palette.zones.size]
                    Zone(player, color, view.winner?.id == player.id, Modifier.weight(1f)) {
                        send(FastestAction.Tap(player.id))
                    }
                }
            }
        }
        BodyText(play.t("Aki előbb koppint a saját zónájára, nyer.", "First to tap their own zone wins."))
    }
}

/** Ready, the task with its pictures, or who was it: what stands over the zones. */
@Composable
private fun Signal(play: Play<FastestAction, FastestState>) {
    val view = play.view
    val signal = view.signal.takeIf { view.phase != FastestPhase.READY }
    val pictured = signal != null && signal.pictures.isNotEmpty() && view.phase != FastestPhase.RESULT
    Column(
        // One height for every picture, so that the zones never move under the fingers.
        Modifier.fillMaxWidth().height(190.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.CenterVertically),
    ) {
        if (pictured) {
            val task = signal!!.task[play.language]
            val style = LocalPartyType.current.titleM.copy(textAlign = TextAlign.Center)
            Text(task, style = style, color = Palette.yellow)
            view.picture?.let { Picture(it, play.language) }
        } else {
            val (word, color) = headline(play)
            NeonWord(word, color, if (view.phase == FastestPhase.GO) 72 else 44)
        }
    }
}

private fun headline(play: Play<FastestAction, FastestState>): Pair<String, Color> {
    val view = play.view
    return when (view.phase) {
        FastestPhase.READY -> play.t("Készen?", "Ready?") to Palette.orange

        FastestPhase.WAIT -> play.t("Várj…", "Wait…") to Palette.pink

        FastestPhase.GO -> play.t("MOST!", "NOW!") to Palette.green

        FastestPhase.RESULT -> (
            view.winner?.name
                ?: view.falseStart?.let { play.t("Elsiette: ${it.name}", "Wrong moment: ${it.name}") }
                ?: play.t("Lecsúszott!", "Missed it!")
            ) to Palette.gold
    }
}

private val Tints = listOf(Palette.err, Palette.teal, Palette.green, Palette.yellow)

@Composable
internal fun Picture(picture: Stimulus, language: Language) {
    val mouse = picture.mouse
    if (mouse != null) {
        Maze(mouse, language)
        return
    }
    val style = LocalPartyType.current.displayM.copy(textAlign = TextAlign.Center)
    BasicText(
        picture.text[language],
        Modifier.fillMaxWidth(),
        style = style.copy(color = picture.tint?.let { Tints[it] } ?: Palette.tx),
        maxLines = 2,
        autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 40.sp),
    )
}

/** One player's part of the screen. */
@Composable
private fun Zone(player: Player, color: Color, won: Boolean, modifier: Modifier, onTap: () -> Unit) {
    val tap by rememberUpdatedState(onTap)
    val frame = if (won) Palette.green else color
    Box(
        modifier.height(180.dp).glow(frame, Radii.large, Glow.HINT)
            .background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.55f))), Radii.large)
            .border(if (won) 3.dp else 1.dp, frame, Radii.large)
            .pointerInput(player.id) {
                awaitEachGesture {
                    awaitFirstDown()
                    tap()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        // A long name set large gets smaller rather than broken in two.
        val style = LocalPartyType.current.displayM
        BasicText(
            player.name,
            Modifier.padding(horizontal = 4.dp),
            style = style.copy(color = Palette.tx),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = SMALLEST_NAME, maxFontSize = style.fontSize),
        )
    }
}
