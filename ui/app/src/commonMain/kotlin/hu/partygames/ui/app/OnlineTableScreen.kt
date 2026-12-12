package hu.partygames.ui.app

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.core.model.Scoreboard
import hu.partygames.core.net.ClientMessage
import hu.partygames.core.net.ClientState
import hu.partygames.core.net.NetJson
import hu.partygames.core.net.ServerMessage
import hu.partygames.core.net.serverNow
import hu.partygames.games.online.OnlineCatalog
import hu.partygames.games.online.table.TableAction
import hu.partygames.games.online.table.TableView
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.SectionCard

internal fun onlineGameName(id: String): LocalizedText = OnlineCatalog.first { it.id == id }.name

/** A table game running on the server. */
@Composable
internal fun OnlineTableScreen(controller: AppController, state: ClientState, room: ServerMessage.Room) {
    val online = controller.online
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val snapshot = requireNotNull(room.game)
    val view = NetJson.decodeFromJsonElement(TableView.serializer(), snapshot.shared)
    val seats = Seats(
        shared = view,
        mine = view.players.filter { it.id in snapshot.seats },
        viewFor = { NetJson.decodeFromJsonElement(TableView.serializer(), snapshot.seats.getValue(it)) },
        language = language,
        send = { online.act(it) },
        now = { state.serverNow() },
        bigScreen = online.screenOnly,
    )
    val count = if (view.finished || view.totalRounds == 1) "" else " · ${view.round}/${view.totalRounds}"

    RecordResult(controller, snapshot.game, view.finished, view.players, snapshot.board, view.scores)
    PartyScreen(
        title = onlineGameName(snapshot.game)[language] + count,
        bottomBar = {
            if (room.host) {
                TableButtons(view, ::t, online::act) { online.client.send(ClientMessage.EndGame) }
                if (!view.finished) {
                    TextButton(onClick = { online.act(TableAction.End) }) { Text(t("Játék vége", "End game")) }
                }
            }
            TextButton(onClick = { online.leave() }) { Text(t("Kilépés a szobából", "Leave the room")) }
        },
    ) {
        if (!state.online) Note(t("Újracsatlakozás…", "Reconnecting…"))
        val standings = view.finished || (view.resting && (view.scores.isNotEmpty() || view.teamScore != null))
        // Nobody can scroll a TV, so there the standings come first, on one line.
        if (standings && online.screenOnly) Ranking(view.players, view.scores, view.teamScore, language)
        if (!view.finished) TableBody(seats)
        if (standings && !online.screenOnly) {
            Standings(view.players, view.scores, view.teamScore, snapshot.board, language)
        }
    }
}

/** Next, or moving on without the stragglers. */
@Composable
internal fun TableButtons(
    view: TableView,
    t: (String, String) -> String,
    send: (TableAction) -> Unit,
    leaveGame: () -> Unit,
) {
    when {
        view.finished -> BigButton(t("Vissza a váróba", "Back to the lobby"), onClick = leaveGame)

        view.resting -> BigButton(t("Tovább", "Next"), onClick = { send(TableAction.Next) })

        // A tap on the screen is what moves these on.
        view.choices.isNotEmpty() -> Unit

        else -> TextButton(onClick = { send(TableAction.Close) }) {
            Text(t("Ne várjunk tovább", "Move on without waiting"))
        }
    }
}

/** Adds a finished game to this phone's evening, once. */
@Composable
internal fun RecordResult(
    controller: AppController,
    game: String,
    finished: Boolean,
    players: List<Player>,
    board: Scoreboard,
    scores: Map<PlayerId, Int>,
) {
    LaunchedEffect(finished) {
        val online = controller.online
        if (finished && !online.recorded && !online.screenOnly) {
            online.recorded = true
            controller.evening.record(game, players, board, scores)
        }
    }
}

@Composable
private fun Ranking(players: List<Player>, scores: Map<PlayerId, Int>, teamScore: Int?, language: Language) {
    if (teamScore != null) Headline("${LocalizedText("Közös pont", "Team score")[language]}: $teamScore")
    if (scores.isNotEmpty()) {
        val ranking = players.sortedByDescending { scores[it.id] ?: 0 }
        Headline(ranking.joinToString("   ") { "${it.name}: ${scores[it.id] ?: 0}" })
    }
}

@Composable
internal fun Standings(
    players: List<Player>,
    scores: Map<PlayerId, Int>,
    teamScore: Int?,
    board: Scoreboard,
    language: Language,
) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    SectionCard {
        if (teamScore != null) Text("${t("Közös pont", "Team score")}: $teamScore")
        players.sortedByDescending { scores[it.id] ?: 0 }.forEach { player ->
            val lost = board.lostPoints[player.id] ?: 0
            val sips = board.sips[player.id] ?: 0
            val penalty = if (lost > 0) "−$lost" else t("$sips korty", plural(sips, "sip"))
            val score = scores[player.id] ?: 0
            Text("${player.name} · ${t("$score pont", plural(score, "point"))} · $penalty")
        }
    }
}
