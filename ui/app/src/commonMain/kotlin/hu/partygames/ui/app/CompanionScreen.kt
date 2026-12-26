package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import hu.partygames.games.cards.Rulebook
import hu.partygames.games.cards.ScoreAction
import hu.partygames.games.cards.ScoreState
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.SectionCard

private const val DIGITS = 6
private val Timers = listOf(30, 60, 120)

/** The companion of a game played with real cards: scores, rules, a timer and a tally of sips. */
@Composable
internal fun CompanionScreen(book: Rulebook, play: Play<ScoreAction, ScoreState>) {
    var rules by remember { mutableStateOf(false) }
    GameFrame(play = play, title = book.name[play.language], end = ScoreAction.End) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!rules, { rules = false }, { Text(play.t("Pontok", "Scores")) })
            FilterChip(rules, { rules = true }, { Text(play.t("Szabályok", "Rules")) })
        }
        if (rules) RulesPage(book, play) else ScorePage(book, play)
    }
}

@Composable
private fun ScorePage(book: Rulebook, play: Play<ScoreAction, ScoreState>) {
    val state = play.view
    if (state.over) {
        Headline("🏆 " + state.leaders.joinToString { state.sideName(it) })
        Note(play.t("Elérte valaki a határt. A „Játék vége” lezárja.", "The target is reached. “End game” closes it."))
    } else {
        Headline("${state.rounds.size + 1}. ${play.t("kör", "round")}")
        Note("${play.t("Oszt", "Dealer")}: ${state.dealer.name}")
    }
    Standings(state, play)
    Entry(book, play)
    if (state.rounds.isNotEmpty()) {
        History(state)
        val undo = LocalUndo.current
        val round = play.t("${state.rounds.size}. kör", "round ${state.rounds.size}")
        TextButton(onClick = {
            play.send(ScoreAction.Undo)
            undo.offer(round) { play.send(ScoreAction.Redo) }
        }) {
            Text(play.t("Utolsó kör törlése", "Delete the last round"))
        }
    }
    Sips(play)
    TurnTimer(play)
}

@Composable
private fun Standings(state: ScoreState, play: Play<ScoreAction, ScoreState>) {
    val order = state.sides.indices.sortedBy { if (state.lowestWins) state.totals[it] else -state.totals[it] }
    SectionCard {
        order.forEach { side ->
            Row(Modifier.fillMaxWidth()) {
                val crown = if (side in state.leaders) "👑 " else ""
                Text(crown + state.sideName(side), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text("${state.totals[side]}", style = MaterialTheme.typography.titleLarge)
            }
        }
        if (state.target > 0) Note("${play.t("Eddig megy", "Plays to")}: ${state.target}")
    }
}

/** A number per side for the round just played. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Entry(book: Rulebook, play: Play<ScoreAction, ScoreState>) {
    val state = play.view
    val typed = remember(state.rounds.size) { mutableStateOf(List(state.sides.size) { "" }) }
    fun set(side: Int, value: String) {
        typed.value = typed.value.mapIndexed { index, old -> if (index == side) value else old }
    }
    state.sides.indices.forEach { side ->
        val value = typed.value[side]
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = value,
                onValueChange = { set(side, it.filter { c -> c.isDigit() || c == '-' }.take(DIGITS)) },
                label = { Text(state.sideName(side)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            // Number keyboards often lack the minus sign.
            TextButton(onClick = { set(side, if (value.startsWith("-")) value.drop(1) else "-$value") }) { Text("±") }
        }
        if (book.bonuses.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                book.bonuses.forEach { bonus ->
                    AssistChip(
                        onClick = { set(side, "${(typed.value[side].toIntOrNull() ?: 0) + bonus.points}") },
                        label = { Text(bonus.label[play.language]) },
                    )
                }
            }
        }
    }
    BigButton(
        play.t("Kör rögzítése", "Write down the round"),
        enabled = typed.value.any { it.toIntOrNull() != null },
        onClick = { play.send(ScoreAction.Enter(typed.value.map { it.toIntOrNull() ?: 0 })) },
    )
}

@Composable
private fun History(state: ScoreState) {
    SectionCard {
        state.rounds.forEachIndexed { round, points ->
            Note("${round + 1}.  " + points.indices.joinToString("   ") { "${state.sideName(it)}: ${points[it]}" })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Sips(play: Play<ScoreAction, ScoreState>) {
    if (play.profile.drinking == 0) return
    Note(play.t("Kortynapló (koppints, ha valaki ivott)", "Sip log (tap when somebody drank)"))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        play.view.players.forEach { player ->
            AssistChip(
                onClick = { play.send(ScoreAction.Sip(player.id)) },
                label = { Text("${player.name} 🍺 ${play.view.sips[player.id] ?: 0}") },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TurnTimer(play: Play<ScoreAction, ScoreState>) {
    // The number of starts makes the same length run again.
    var running by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    Note(play.t("Gondolkodási idő", "Thinking time"))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Timers.forEach { seconds ->
            AssistChip(
                onClick = { running = seconds to (running?.second ?: 0) + 1 },
                label = { Text("⏱ $seconds") },
            )
        }
    }
    running?.let { (seconds, start) -> Countdown(seconds, start) {} }
}

@Composable
private fun RulesPage(book: Rulebook, play: Play<ScoreAction, ScoreState>) {
    val state = play.view
    val language = play.language
    state.own?.let { own ->
        SectionCard(accent = MaterialTheme.colorScheme.tertiary) {
            Text(play.t("Saját szabályotok", "Your own rule"), style = MaterialTheme.typography.titleMedium)
            Text(own)
        }
    }
    book.houseRules.filter { it.key in state.active }.forEach { rule ->
        SectionCard(accent = MaterialTheme.colorScheme.tertiary) { Text(rule.text[language]) }
    }
    book.sections.forEach { section ->
        SectionCard {
            Text(section.title[language], style = MaterialTheme.typography.titleMedium)
            Text(section.body[language])
        }
    }
}
