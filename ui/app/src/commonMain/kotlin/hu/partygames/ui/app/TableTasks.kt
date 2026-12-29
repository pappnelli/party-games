package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.model.Player
import hu.partygames.games.online.table.BOOM
import hu.partygames.games.online.table.SPOKEN
import hu.partygames.games.online.table.TableAction
import hu.partygames.games.online.table.TableView
import hu.partygames.games.online.table.Task
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.ChipRow
import hu.partygames.ui.designsystem.Field
import hu.partygames.ui.designsystem.SideButton
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink
import hu.partygames.ui.designsystem.VoteButton
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private const val SLIDER_FROM = 10
private const val FUSE_MARGIN = 250L
private const val FUSE_FAST = 200L
private const val FUSE_SLOW = 1000L

/** From this long before the end the ticking speeds up. */
private const val FUSE_HURRY = 20_000L
private const val FUSE_REPEAT = 1500L

/** The input a player's task calls for. */
@Composable
internal fun TaskInput(task: Task, view: TableView, player: Player, seats: Seats) {
    val send = { values: List<String> -> seats.send(TableAction.Send(player.id, values, seats.now())) }
    val key = player.id to view.step
    when (task) {
        is Task.Write -> Write(task, view, key, player.language, send)

        is Task.Pick -> {
            view.seconds?.let { Countdown(it, key) {} }
            view.fuseAt?.let { Fuse(it, key, seats.now) { send(listOf(BOOM)) } }
            if (task.count == 1) {
                task.options.forEachIndexed { index, option ->
                    VoteButton(option[player.language], onClick = { send(listOf("$index")) })
                }
            } else {
                PickSeveral(task, key, player.language, send)
            }
            BadCardChooser(task.options, player.language)
        }

        is Task.Rate -> Rate(task, key, player.language, send)

        is Task.Colour -> {
            val confirm = LocalizedText("Ez az", "This one")[player.language]
            ColourBoard(task.grid, confirm) { send(listOf("$it")) }
        }

        is Task.Buzz -> if (task.pictures.isEmpty()) {
            Buzzer(task.goAt, key, player.language, seats.now) { send(listOf("buzz")) }
        } else {
            SignalBuzzer(task, key, player.language, seats.now) { send(listOf("buzz")) }
        }

        is Task.Bingo -> {
            BingoCard(task, key, player.language, send)
            BadCardChooser(task.cells.map { it.text }, player.language)
        }

        is Task.Photo -> PhotoInput(task, key, player.language, send)

        // The cards themselves are tapped in the hand.
        is Task.Play -> PlayButtons(task.actions.map { it[player.language] }) { send(listOf("a$it")) }

        is Task.Draw -> {
            view.seconds?.let { Countdown(it, key) { send(listOf("done")) } }
            DrawTask(task, key, player.language, send)
        }
    }
}

/**
 * Burns unseen, ticking faster towards the end. When the time is up the alarm sounds, and the screen keeps
 * saying so until the game moves on.
 */
@Composable
private fun Fuse(at: Long, key: Any, now: () -> Long, onBoom: () -> Unit) {
    val platform = LocalPlatform.current
    LaunchedEffect(key, at) {
        while (now() < at + FUSE_MARGIN) {
            platform.tick()
            val left = (at - now()).coerceIn(0, FUSE_HURRY)
            val pause = FUSE_FAST + (FUSE_SLOW - FUSE_FAST) * left / FUSE_HURRY
            delay(minOf(pause, at + FUSE_MARGIN - now()))
        }
        platform.alarm()
        while (true) {
            onBoom()
            delay(FUSE_REPEAT)
        }
    }
}

@Composable
private fun Write(task: Task.Write, view: TableView, key: Any, language: Language, send: (List<String>) -> Unit) {
    val typed = remember(key) { mutableStateListOf(*Array(task.fields.size) { "" }) }
    // When the time is up whatever has been typed goes in.
    view.seconds?.let { Countdown(it, key) { send(typed.toList()) } }
    val ready = task.optional || typed.all { it.isNotBlank() }
    val label = LocalizedText("Beküldöm", "Send")[language]
    val single = task.fields.size == 1
    task.fields.forEachIndexed { index, name ->
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small), verticalAlignment = Alignment.Bottom) {
            Field(
                typed.getOrElse(index) { "" },
                { typed[index] = it.take(task.maxLength) },
                modifier = Modifier.weight(1f),
                label = name[language],
            )
            if (single) SideButton(label, { send(typed.toList()) }, ready)
        }
    }
    if (!single) BigButton(label, onClick = { send(typed.toList()) }, enabled = ready)
    if (task.spoken) {
        TextLink(LocalizedText("Szóban mondom", "I'll say it aloud")[language], {
            send(listOf(SPOKEN))
        }, icon = "megaphone")
    }
}

/** Exactly [Task.Pick.count] of the options, or any number of them when the count is zero. */
@Composable
private fun PickSeveral(task: Task.Pick, key: Any, language: Language, send: (List<String>) -> Unit) {
    val chosen = remember(key) { mutableStateListOf<Int>() }
    task.options.forEachIndexed { index, option ->
        VoteButton(
            option[language],
            onClick = { if (index in chosen) chosen.remove(index) else chosen.add(index) },
            selected = index in chosen,
        )
    }
    BigButton(
        LocalizedText("Beküldöm", "Send")[language],
        onClick = { send(chosen.map { "$it" }) },
        enabled = task.count == 0 || chosen.size == task.count,
    )
}

/** Short scales are chips, long ones a slider. */
@Composable
private fun Rate(task: Task.Rate, key: Any, language: Language, send: (List<String>) -> Unit) {
    val accent = familyAccent()
    if (task.max - task.min < SLIDER_FROM) {
        ChipRow {
            for (value in task.min..task.max) {
                Chip("$value", onClick = { send(listOf("$value")) })
            }
        }
    } else {
        var value by remember(key) { mutableStateOf((task.min + task.max) / 2f) }
        Headline("${value.roundToInt()}")
        GuessSlider(value, task.min.toFloat()..task.max.toFloat(), accent.glow) { value = it }
        BigButton(
            LocalizedText("Ez a tippem", "Lock it in")[language],
            onClick = { send(listOf("${value.roundToInt()}")) },
        )
    }
}
