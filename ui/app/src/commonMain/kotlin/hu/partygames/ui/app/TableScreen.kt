@file:Suppress("MatchingDeclarationName")

package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.games.online.table.Line
import hu.partygames.games.online.table.TableAction
import hu.partygames.games.online.table.TableView
import hu.partygames.games.online.table.Task
import hu.partygames.ui.designsystem.SectionCard

/** What the table screens need, whether the game runs on a server or on this phone. */
internal class Seats(
    val shared: TableView,
    /** The players holding this device; empty on a big screen. */
    val mine: List<Player>,
    val viewFor: (PlayerId) -> TableView,
    val language: Language,
    val send: (TableAction) -> Unit,
    /** The time the game runs on. */
    val now: () -> Long,
    /** A TV cannot be scrolled, so lists are laid out more tightly there. */
    val bigScreen: Boolean = false,
)

/** The body of every table game: the common table, or one player's own move. */
@Composable
internal fun TableBody(seats: Seats) {
    val shared = seats.shared
    Narration(seats)
    when {
        // A board stays on the screen through all its phases, so that the pawns can walk.
        shared.choices.isNotEmpty() || shared.track.isNotEmpty() -> Choices(seats)

        // A phone of one's own always shows that player's view, secret included.
        seats.mine.size == 1 -> Own(seats, seats.mine.single())

        else -> {
            val waiting = seats.mine.filter { it.id in shared.expected && it.id !in shared.done }
            when {
                waiting.isEmpty() -> Common(seats)
                shared.direct -> Own(seats, waiting.first())
                else -> Passed(seats, waiting)
            }
        }
    }
}

/** A result anybody at the table may tap in; a big screen only shows it. */
@Composable
private fun Choices(seats: Seats) {
    val view = seats.shared
    view.title?.let { title -> BilingualCard(view.players, seats.language) { title[it] } }
    view.info?.let { info -> Note(shared(view.players, seats.language) { info[it] }) }
    view.info?.let { BadCardButton(it, seats.language) }
    view.status?.let { status -> Note(shared(view.players, seats.language) { status[it] }) }
    // With nobody to wait for, anybody at the screen may tap.
    seats.mine.firstOrNull { view.resting || it.id in view.expected }?.let { player ->
        view.choices.forEachIndexed { index, choice ->
            SecondaryButton(choice[player.language]) {
                seats.send(TableAction.Send(player.id, listOf("$index"), seats.now()))
            }
        }
    }
    BoardTrack(view, seats.bigScreen)
    BoardLines(view, view.players, seats.language)
    Translations(view.typed, seats.language)
}

/** Several players share the phone: ask for the right one before showing anything. */
@Composable
private fun Passed(seats: Seats, waiting: List<Player>) {
    // Bingo never finishes a turn, so the players choose who holds the phone.
    var chosen by remember(seats.shared.step) { mutableStateOf<PlayerId?>(null) }
    val player = waiting.firstOrNull { it.id == chosen } ?: waiting.first()
    var shown by remember(player.id, seats.shared.step) { mutableStateOf(false) }
    if (shown) {
        if (seats.viewFor(player.id).task is Task.Bingo) {
            PlayerChips(waiting, setOf(player.id)) { chosen = it }
        }
        Own(seats, player)
    } else {
        HandOver(player) { shown = true }
    }
}

@Composable
private fun Own(seats: Seats, player: Player) {
    val view = seats.viewFor(player.id)
    val language = player.language
    val players = listOf(player)
    view.title?.let { title -> BilingualCard(players, language) { title[it] } }
    view.info?.let { Note(it[language]) }
    view.info?.let { BadCardButton(it, language) }
    view.status?.let { Note(it[language]) }
    Secret(view.secret, language)
    view.grid?.let { ColourBoard(it) }
    CardRow(view.cards, language, thrown = true)
    CardRow(view.hand, language) { seats.send(TableAction.Send(player.id, listOf(it), seats.now())) }
    view.help.forEach { Note(it[language]) }
    view.seconds?.takeIf { view.task == null }?.let { Countdown(it, view.step) {} }
    view.drawing?.let { ShownDrawing(it, view.step, language, seats.bigScreen) }
    if (view.chain.isNotEmpty() && !seats.bigScreen) SaveChain(view.chain, language)
    // Pictures travel once per device, in the shared view.
    SharedPhotos(seats.shared.photos, seats.bigScreen)
    val task = view.task
    if (task == null) {
        if (view.expected.isNotEmpty()) Progress(view, seats.language)
        BoardLines(view, players, language)
    } else {
        TaskInput(task, view, player, seats)
    }
    Translations(view.typed, language)
}

/** The drawing and the lines of the board; side by side on a TV, which cannot be scrolled. */
@Composable
private fun Shown(seats: Seats) {
    val view = seats.shared
    val drawing = view.drawing
    val picture: @Composable () -> Unit = {
        drawing?.let { ShownDrawing(it, view.step, seats.language, seats.bigScreen) }
    }
    when {
        seats.bigScreen && drawing != null && view.board.isNotEmpty() ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f)) { picture() }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BoardLines(view, view.players, seats.language)
                }
            }

        seats.bigScreen && view.board.size > 2 -> TwoColumns(view, view.players, seats.language)

        else -> {
            picture()
            BoardLines(view, view.players, seats.language)
        }
    }
}

@Composable
private fun Common(seats: Seats) {
    val view = seats.shared
    val players = view.players
    view.title?.let { title -> BilingualCard(players, seats.language) { title[it] } }
    view.info?.let { info -> Note(shared(players, seats.language) { info[it] }) }
    view.info?.let { BadCardButton(it, seats.language) }
    view.status?.let { status -> Note(shared(players, seats.language) { status[it] }) }
    view.grid?.let { ColourBoard(it) }
    CardRow(view.cards, seats.language, thrown = true)
    view.seconds?.let { Countdown(it, view.step) {} }
    SharedPhotos(view.photos, seats.bigScreen)
    Shown(seats)
    Translations(view.typed, seats.language)
    if (view.chain.isNotEmpty() && !seats.bigScreen) SaveChain(view.chain, seats.language)
    if (view.expected.isNotEmpty()) Progress(view, seats.language)
    seats.mine.forEach { player ->
        val own = seats.viewFor(player.id)
        if (own.secret.isNotEmpty() || own.hand.isNotEmpty()) {
            var open by remember(player.id, view.step) { mutableStateOf(false) }
            SecondaryButton("${player.name}: ${LocalizedText("titok", "secret")[player.language]}") { open = !open }
            if (open) {
                Secret(own.secret, player.language)
                CardRow(own.hand, player.language)
                own.help.forEach { Note(it[player.language]) }
            }
        }
    }
}

@Composable
private fun Secret(lines: List<LocalizedText>, language: Language) {
    if (lines.isEmpty()) return
    SectionCard(accent = MaterialTheme.colorScheme.tertiary) {
        lines.forEach {
            Text(it[language], style = MaterialTheme.typography.titleMedium)
            BadCardButton(it, language)
        }
    }
}

@Composable
private fun Progress(view: TableView, language: Language) {
    Headline("${view.done.intersect(view.expected).size}/${view.expected.size}")
    val waiting = LocalizedText("Várunk még…", "Still waiting…")
    Note(shared(view.players, language) { waiting[it] })
}

@Composable
private fun BoardLines(view: TableView, players: List<Player>, language: Language) {
    view.board.forEach { BoardLine(it, players, language) }
    BadCardChooser(view.board.map { it.text }, language)
}

@Composable
private fun TwoColumns(view: TableView, players: List<Player>, language: Language) {
    view.board.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pair.forEach { Box(Modifier.weight(1f)) { BoardLine(it, players, language) } }
        }
    }
}

@Composable
private fun BoardLine(line: Line, players: List<Player>, language: Language) {
    SectionCard(accent = if (line.strong) MaterialTheme.colorScheme.primary else null) {
        Text(shared(players, language) { line.text[it] }, style = MaterialTheme.typography.titleMedium)
        line.notes.forEach { note -> Note(shared(players, language) { note[it] }) }
    }
}
