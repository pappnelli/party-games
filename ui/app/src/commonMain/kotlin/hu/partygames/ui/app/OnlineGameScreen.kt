package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Player
import hu.partygames.core.net.ClientMessage
import hu.partygames.core.net.ClientState
import hu.partygames.core.net.NetJson
import hu.partygames.core.net.ServerMessage
import hu.partygames.games.online.OptionView
import hu.partygames.games.online.PromptAction
import hu.partygames.games.online.PromptMode
import hu.partygames.games.online.PromptPhase
import hu.partygames.games.online.PromptView
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.SectionCard

/** Beyond this a TV shows the answers in three columns. */
private const val MANY_ANSWERS = 6

/** The games where everyone writes, then votes; the rest are table games. */
internal val PromptGameIds = setOf("punchline", "bluff", "herd")

/** Everything the pieces of the online game screen need. */
private class Table(val controller: AppController, val room: ServerMessage.Room, val state: ClientState) {
    val online = controller.online
    val language = controller.language
    val snapshot = requireNotNull(room.game)
    val view: PromptView = NetJson.decodeFromJsonElement(PromptView.serializer(), snapshot.shared)
    val mine: List<Player> = view.players.filter { it.id in snapshot.seats }

    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]

    /** For what the whole table reads: every language the players have. */
    @Composable
    fun both(hu: String, en: String) = shared(view.players, language) { LocalizedText(hu, en)[it] }

    fun viewOf(player: Player): PromptView =
        NetJson.decodeFromJsonElement(PromptView.serializer(), snapshot.seats.getValue(player.id))

    /** The first player of this phone who still has something to do. */
    val next: Player?
        get() = when (view.phase) {
            PromptPhase.WRITE -> mine.firstOrNull { it.id !in view.answered && it.id != view.about }
            PromptPhase.VOTE -> mine.firstOrNull { it.id in view.voters && it.id !in view.voted }
            PromptPhase.REVEAL -> null
        }
}

@Composable
internal fun OnlineGameScreen(controller: AppController, state: ClientState, room: ServerMessage.Room) {
    val table = Table(controller, room, state)
    val view = table.view
    val title = "${onlineGameName(table.snapshot.game)[table.language]} · ${view.round}/${view.totalRounds}"

    RecordResult(controller, table.snapshot.game, view.finished, view.players, table.snapshot.board, view.scores)
    PartyScreen(title = title, bottomBar = { HostButtons(table) }) {
        if (!state.online) Note(table.t("Újracsatlakozás…", "Reconnecting…"))
        val player = table.next
        when {
            view.finished -> Results(table)

            player != null -> Turn(table, player)

            else -> {
                BilingualCard(view.players, table.language) { view.prompt[it] }
                if (view.phase == PromptPhase.REVEAL) Reveal(table) else Waiting(table)
            }
        }
    }
}

/** One player's own move. A shared phone first asks for the right person. */
@Composable
private fun Turn(table: Table, player: Player) {
    val view = table.viewOf(player)
    var shown by remember(player.id, view.round, view.phase) { mutableStateOf(table.mine.size == 1) }
    var typed by remember(player.id, view.round) { mutableStateOf("") }
    if (!shown) {
        HandOver(player) { shown = true }
        return
    }
    BilingualCard(listOf(player), player.language) { view.prompt[it] }
    if (view.phase == PromptPhase.WRITE) {
        Note(
            when (view.mode) {
                PromptMode.PUNCHLINE -> player.t("Írj valami vicceset!", "Write something funny!")
                PromptMode.BLUFF -> player.t("Írj hihető hamis választ!", "Make up a believable answer!")
                PromptMode.HERD -> player.t("Írd azt, amit a többség fog!", "Write what most others will!")
            },
        )
        OutlinedTextField(
            value = typed,
            onValueChange = { typed = it.take(80) },
            label = { Text(player.t("A válaszod", "Your answer")) },
            modifier = Modifier.fillMaxWidth(),
        )
        BigButton(player.t("Beküldöm", "Send"), onClick = {
            table.online.act(PromptAction.Answer(player.id, typed))
        }, enabled = typed.isNotBlank())
    } else {
        Note(
            if (view.mode == PromptMode.BLUFF) {
                player.t("Melyik az igazi?", "Which one is true?")
            } else {
                player.t("Melyik a legjobb?", "Which one is the best?")
            },
        )
        view.options.forEachIndexed { index, option ->
            if (!option.mine) {
                SecondaryButton(option.text[player.language]) {
                    table.online.act(PromptAction.Vote(player.id, index))
                }
            }
        }
        Translations(view.typed, player.language)
    }
}

@Composable
private fun Waiting(table: Table) {
    val view = table.view
    if (view.phase == PromptPhase.WRITE) {
        view.players.firstOrNull { it.id == view.about }?.let {
            Note(table.both("${it.name} most kimarad: róla szól a kérdés.", "${it.name} sits out: it is about them."))
        }
        Headline("${view.answered.size}/${view.players.size - if (view.about == null) 0 else 1}")
        Note(table.both("Írnak még…", "Still writing…"))
    } else {
        view.options.forEach { option ->
            SectionCard { Text(shared(view.players, table.language) { option.text[it] }) }
        }
        Headline("${view.voted.size}/${view.voters.size}")
        Note(table.both("Szavaznak még…", "Still voting…"))
        Translations(view.typed, table.language)
    }
}

@Composable
private fun Reveal(table: Table) {
    val view = table.view
    // Nobody can scroll a TV, so there the standings come first, on one line, and the answers stand side by side.
    val tv = table.online.screenOnly
    if (tv) Scoreline(view.players, view.scores)
    val ordered = view.options.sortedByDescending { it.voters.size + it.authors.size }
    val across = when {
        !tv -> 1
        ordered.size > MANY_ANSWERS -> 3
        else -> 2
    }
    ordered.chunked(across).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { Box(Modifier.weight(1f)) { RevealedAnswer(table, it) } }
            repeat(across - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    Translations(view.typed, table.language)
    if (!table.online.screenOnly) Results(table)
}

@Composable
private fun RevealedAnswer(table: Table, option: OptionView) {
    val view = table.view
    val names = view.players.associate { it.id to it.name }
    SectionCard {
        val mark = if (option.truth) "${table.both("IGAZ", "TRUE")}: " else ""
        Text(
            mark + shared(view.players, table.language) { option.text[it] },
            style = MaterialTheme.typography.titleLarge,
        )
        if (option.authors.isNotEmpty()) {
            Note(
                "${table.both("Írta", "By")}: ${option.authors.joinToString {
                    names.getValue(it)
                }}",
            )
        }
        if (option.voters.isNotEmpty()) {
            Note(
                "${table.both("Szavazott", "Votes")}: ${option.voters.joinToString {
                    names.getValue(it)
                }}",
            )
        }
    }
}

@Composable
private fun Results(table: Table) {
    Standings(table.view.players, table.view.scores, null, table.snapshot.board, table.language)
}

@Composable
private fun HostButtons(table: Table) {
    val view = table.view
    if (table.room.host) {
        when {
            view.finished -> BigButton(table.t("Vissza a váróba", "Back to the lobby"), onClick = {
                table.online.client.send(ClientMessage.EndGame)
            })

            view.phase == PromptPhase.REVEAL -> BigButton(
                if (view.round < view.totalRounds) table.t("Következő", "Next") else table.t("Vége", "Finish"),
                onClick = { table.online.act(PromptAction.Next) },
            )

            else -> TextButton(onClick = { table.online.act(PromptAction.Close) }) {
                Text(table.t("Ne várjunk tovább", "Move on without waiting"))
            }
        }
    }
    if (table.room.host && !view.finished) {
        TextButton(onClick = { table.online.act(PromptAction.End) }) { Text(table.t("Játék vége", "End game")) }
    }
    TextButton(onClick = { table.online.leave() }) { Text(table.t("Kilépés a szobából", "Leave the room")) }
}
