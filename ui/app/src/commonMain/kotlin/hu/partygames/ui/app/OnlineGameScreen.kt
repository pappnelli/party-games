package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Field
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.SectionTitle
import hu.partygames.ui.designsystem.TextLink
import hu.partygames.ui.designsystem.VoteButton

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
    val title = onlineGameName(table.snapshot.game)[table.language]
    val round = "${view.round}/${view.totalRounds}"
    val phase = if (view.finished) PromptPhase.REVEAL else view.phase
    val subtitle = when (phase) {
        PromptPhase.WRITE -> table.t("online · írás", "online · writing")
        PromptPhase.VOTE -> table.t("online · szavazás", "online · voting")
        PromptPhase.REVEAL -> table.t("online · eredmény", "online · results")
    }

    RecordResult(controller, table.snapshot.game, view.finished, view.players, table.snapshot.board, view.scores)
    PartyScreen(
        title = title,
        heading = Heading(
            subtitle = if (table.online.screenOnly) roomPart(state, table.language) else subtitle,
            code = round,
            small = true,
            low = !table.online.screenOnly,
            scene = playScene(table.snapshot.game),
        ),
        bottomBar = { HostButtons(table) },
    ) {
        if (!state.online) Offline(table.language)
        val player = table.next
        if (!view.finished) RoomTwists(controller, room, "${view.round}") { it[table.language] }
        when {
            view.finished && table.online.screenOnly -> Podium(view.players, view.scores, table.language)

            view.finished -> Results(table)

            player != null -> Turn(table, player)

            else -> {
                Question(view.players, table.language, round) { view.prompt[it] }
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
    Question(listOf(player), player.language, player.name) { view.prompt[it] }
    if (view.phase == PromptPhase.WRITE) {
        Note(
            when (view.mode) {
                PromptMode.PUNCHLINE -> player.t("Írj valami vicceset!", "Write something funny!")
                PromptMode.BLUFF -> player.t("Írj hihető hamis választ!", "Make up a believable answer!")
                PromptMode.HERD -> player.t("Írd azt, amit a többség fog!", "Write what most others will!")
            },
        )
        Field(typed, { typed = it.take(80) }, label = player.t("A válaszod", "Your answer"))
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
                VoteButton(option.text[player.language], onClick = {
                    table.online.act(PromptAction.Vote(player.id, index))
                })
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
        val writers = view.players.filter { it.id != view.about }
        Progress(table.both("Már beküldte", "Already sent"), writers, view.answered.toSet())
        Note(table.both("Írnak még…", "Still writing…"))
    } else {
        Options(table)
        val voters = view.players.filter { it.id in view.voters }
        Progress(table.both("Már szavazott", "Already voted"), voters, view.voted.toSet())
        Note(table.both("Szavaznak még…", "Still voting…"))
        Translations(view.typed, table.language)
    }
}

/** The answers being voted on; on a TV they are large and stand side by side, to be read from the sofa. */
@Composable
private fun Options(table: Table) {
    val view = table.view
    val tv = table.online.screenOnly
    view.options.chunked(if (tv) 2 else 1).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { option ->
                Box(Modifier.weight(1f)) {
                    SectionCard {
                        val text = shared(view.players, table.language) { option.text[it] }
                        if (tv) SectionTitle(text) else BodyText(text)
                    }
                }
            }
            if (tv && row.size < 2) Spacer(Modifier.weight(1f))
        }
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
    SectionCard(accent = if (option.truth) Palette.teal else null) {
        if (option.truth) Caption(table.both("IGAZ", "TRUE"), Palette.teal)
        SectionTitle(shared(view.players, table.language) { option.text[it] })
        if (option.authors.isNotEmpty()) {
            val by = option.authors.joinToString { names.getValue(it) }
            Note("${table.both("Írta", "By")}: $by")
        }
        if (option.voters.isNotEmpty()) {
            val votes = option.voters.joinToString { names.getValue(it) }
            Note("${table.both("Szavazott", "Votes")}: $votes")
        }
    }
}

@Composable
private fun Results(table: Table) {
    Standings(table.view.players, table.view.scores, null, table.snapshot.board, table.language)
}

@Composable
private fun HostButtons(table: Table) = GameButtons {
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

            else -> TextLink(table.t("Nem várunk", "Skip waiting"), {
                table.online.act(PromptAction.Close)
            }, icon = "clock")
        }
    }
    if (table.room.host && !view.finished) {
        TextLink(table.t("Játék vége", "End game"), { table.online.act(PromptAction.End) }, icon = "x-circle")
    }
    TextLink(table.t("Kilépés", "Leave"), { table.online.leave() }, icon = "sign-out")
}
