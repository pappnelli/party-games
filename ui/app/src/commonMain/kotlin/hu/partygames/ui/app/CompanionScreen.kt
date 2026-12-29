package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import hu.partygames.core.content.LocalizedText
import hu.partygames.games.cards.Rulebook
import hu.partygames.games.cards.ScoreAction
import hu.partygames.games.cards.ScoreState
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.ChipRow
import hu.partygames.ui.designsystem.Field
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.ScoreRow
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.Segmented
import hu.partygames.ui.designsystem.SettingGroup
import hu.partygames.ui.designsystem.Shout
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink

private const val DIGITS = 6
private val Timers = listOf(30, 60, 120)

/** The companion of a game played with real cards: scores, rules, a timer and a tally of sips. */
@Composable
internal fun CompanionScreen(book: Rulebook, play: Play<ScoreAction, ScoreState>) {
    var rules by remember { mutableStateOf(false) }
    val subtitle = play.t("kísérő", "companion")
    val target = play.view.target
    val count = if (target > 0) "${play.t("cél", "target")}: $target" else "${play.view.players.size}"
    GameFrame(
        play = play,
        title = book.name[play.language],
        end = ScoreAction.End,
        heading = deckHeading(subtitle, count),
        moment = "companion",
    ) {
        Segmented(listOf(play.t("Pontok", "Scores"), play.t("Szabályok", "Rules")), if (rules) 1 else 0) {
            rules = it == 1
        }
        if (rules) RulesPage(book, play) else ScorePage(book, play)
    }
}

@Composable
private fun ScorePage(book: Rulebook, play: Play<ScoreAction, ScoreState>) {
    val state = play.view
    if (state.over) {
        val winners = state.leaders.joinToString { state.sideName(it) }
        Shout("trophy", winners, Accents.yellow, IconGrad.YELLOW)
        Centered(play.t("Elérte valaki a határt. A „Játék vége” lezárja.", "Target reached. “End game” closes it."))
    } else {
        Centered(
            "${state.rounds.size + 1}. ${play.t("kör", "round")} · ${play.t("oszt", "dealer")}: ${state.dealer.name}",
        )
    }
    Standings(state)
    Entry(book, play)
    if (state.rounds.isNotEmpty()) {
        History(state)
        val undo = LocalUndo.current
        val round = play.t("${state.rounds.size}. kör", "round ${state.rounds.size}")
        TextLink(
            play.t("Utolsó kör törlése", "Delete the last round"),
            {
                play.send(ScoreAction.Undo)
                undo.offer(round) { play.send(ScoreAction.Redo) }
            },
            icon = "arrow-counter-clockwise",
        )
    }
    Sips(play)
    TurnTimer(play)
}

@Composable
private fun Standings(state: ScoreState) {
    val order = state.sides.indices.sortedBy { if (state.lowestWins) state.totals[it] else -state.totals[it] }
    SettingGroup {
        order.forEachIndexed { place, side ->
            ScoreRow(
                place + 1,
                state.sideName(side),
                "${state.totals[side]}",
                Palette.lights[side % Palette.lights.size],
                leader = state.rounds.isNotEmpty() && side in state.leaders,
            )
        }
    }
}

/** A number per side for the round just played. */
@Composable
private fun Entry(book: Rulebook, play: Play<ScoreAction, ScoreState>) {
    val state = play.view
    val typed = remember(state.rounds.size) { mutableStateOf(List(state.sides.size) { "" }) }
    fun set(side: Int, value: String) {
        typed.value = typed.value.mapIndexed { index, old -> if (index == side) value else old }
    }
    state.sides.indices.forEach { side ->
        val value = typed.value[side]
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            Field(
                value,
                { set(side, it.filter { c -> c.isDigit() || c == '-' }.take(DIGITS)) },
                Modifier.weight(1f),
                label = state.sideName(side),
                keyboard = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            // Number keyboards often lack the minus sign.
            Chip("±", onClick = { set(side, if (value.startsWith("-")) value.drop(1) else "-$value") })
        }
        if (book.bonuses.isNotEmpty()) {
            ChipRow {
                book.bonuses.forEach { bonus ->
                    Chip(bonus.label[play.language], onClick = {
                        set(side, "${(typed.value[side].toIntOrNull() ?: 0) + bonus.points}")
                    })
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
            val line = points.indices.joinToString("   ") { "${state.sideName(it)}: ${points[it]}" }
            BodyText("${round + 1}.  $line")
        }
    }
}

@Composable
private fun Sips(play: Play<ScoreAction, ScoreState>) {
    if (play.profile.drinking == 0) return
    Caption(play.t("Kortynapló (koppints, ha valaki ivott)", "Sip log (tap when somebody drank)"))
    ChipRow {
        play.view.players.forEach { player ->
            Chip(
                "${player.name} · ${play.view.sips[player.id] ?: 0}",
                onClick = { play.send(ScoreAction.Sip(player.id)) },
                icon = "beer-stein",
            )
        }
    }
}

@Composable
private fun TurnTimer(play: Play<ScoreAction, ScoreState>) {
    // The number of starts makes the same length run again.
    var running by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    Caption(play.t("Gondolkodási idő (mp)", "Thinking time (s)"))
    ChipRow {
        Timers.forEach { seconds ->
            Chip("$seconds", onClick = { running = seconds to (running?.second ?: 0) + 1 }, icon = "timer")
        }
    }
    running?.let { (seconds, start) -> Countdown(seconds, start) {} }
}

/** The rules, searchable; a section opens when tapped. */
@Composable
private fun RulesPage(book: Rulebook, play: Play<ScoreAction, ScoreState>) {
    val state = play.view
    val language = play.language
    var search by remember { mutableStateOf("") }
    var open by remember { mutableStateOf(setOf<Int>()) }
    val house = listOfNotNull(state.own) +
        book.houseRules.filter { it.key in state.active }.map { it.text[language] }
    house.forEach { rule ->
        SectionCard(accent = Palette.green) {
            Caption(play.t("Házi szabály", "House rule"), Palette.green)
            BodyText(rule)
        }
    }
    Field(search, { search = it }, placeholder = LocalizedText("Keress a szabályokban", "Search the rules")[language])
    book.sections.forEachIndexed { index, section ->
        val title = section.title[language]
        val body = section.body[language]
        if (search.isNotBlank() && !"$title $body".contains(search.trim(), ignoreCase = true)) return@forEachIndexed
        // What was searched for is shown at once.
        val shown = index in open || search.isNotBlank()
        SectionCard(onClick = { open = if (index in open) open - index else open + index }) {
            Caption(title, if (shown) Palette.green else Palette.tx2)
            if (shown) BodyText(body)
        }
    }
}
