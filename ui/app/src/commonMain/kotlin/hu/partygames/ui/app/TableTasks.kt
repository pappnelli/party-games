package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.model.Player
import hu.partygames.games.online.table.BOOM
import hu.partygames.games.online.table.TableAction
import hu.partygames.games.online.table.TableView
import hu.partygames.games.online.table.Task
import hu.partygames.ui.designsystem.BigButton
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private const val SLIDER_FROM = 11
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
                    SecondaryButton(option[player.language]) { send(listOf("$index")) }
                }
            } else {
                PickSeveral(task, key, player.language, send)
            }
            BadCardChooser(task.options, player.language)
        }

        is Task.Rate -> Rate(task, key, player.language, send)

        is Task.Colour -> ColourBoard(task.grid) { send(listOf("$it")) }

        is Task.Buzz -> Buzzer(task.goAt, key, player.language, seats.now) { send(listOf("buzz")) }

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
    task.fields.forEachIndexed { index, label ->
        OutlinedTextField(
            value = typed.getOrElse(index) { "" },
            onValueChange = { typed[index] = it.take(task.maxLength) },
            label = { Text(label[language]) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
    BigButton(
        LocalizedText("Beküldöm", "Send")[language],
        onClick = { send(typed.toList()) },
        enabled = task.optional || typed.all { it.isNotBlank() },
    )
}

/** Exactly [Task.Pick.count] of the options, or any number of them when the count is zero. */
@Composable
private fun PickSeveral(task: Task.Pick, key: Any, language: Language, send: (List<String>) -> Unit) {
    val chosen = remember(key) { mutableStateListOf<Int>() }
    task.options.forEachIndexed { index, option ->
        FilterChip(
            selected = index in chosen,
            onClick = { if (index in chosen) chosen.remove(index) else chosen.add(index) },
            label = { Text(option[language], style = MaterialTheme.typography.titleMedium) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
    BigButton(
        LocalizedText("Beküldöm", "Send")[language],
        onClick = { send(chosen.map { "$it" }) },
        enabled = task.count == 0 || chosen.size == task.count,
    )
}

/** Short scales are buttons, long ones a slider. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Rate(task: Task.Rate, key: Any, language: Language, send: (List<String>) -> Unit) {
    if (task.max - task.min < SLIDER_FROM) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (value in task.min..task.max) {
                FilterChip(
                    selected = false,
                    onClick = { send(listOf("$value")) },
                    label = { Text("$value", style = MaterialTheme.typography.titleLarge) },
                )
            }
        }
    } else {
        var value by remember(key) { mutableStateOf((task.min + task.max) / 2f) }
        Headline("${value.roundToInt()}")
        Slider(value = value, onValueChange = { value = it }, valueRange = task.min.toFloat()..task.max.toFloat())
        BigButton(LocalizedText("Ez a tippem", "Lock it in")[language], onClick = {
            send(listOf("${value.roundToInt()}"))
        })
    }
}
