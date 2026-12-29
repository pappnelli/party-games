package hu.partygames.ui.app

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
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.ScoreRow
import hu.partygames.ui.designsystem.Shout
import hu.partygames.ui.designsystem.TextLink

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
    val count = if (view.finished || view.totalRounds == 1) "" else "${view.round}/${view.totalRounds}"

    RecordResult(controller, snapshot.game, view.finished, view.players, snapshot.board, view.scores)
    PartyScreen(
        title = onlineGameName(snapshot.game)[language],
        heading = Heading(
            subtitle = when {
                online.screenOnly -> roomPart(state, language)
                view.finished -> t("online · eredmény", "online · results")
                else -> "online"
            },
            code = count.ifEmpty { null },
            small = true,
            low = !online.screenOnly,
            scene = playScene(snapshot.game),
        ),
        bottomBar = {
            GameButtons {
                if (room.host) {
                    TableButtons(view, ::t, online::act) { online.client.send(ClientMessage.EndGame) }
                    if (!view.finished) {
                        TextLink(t("Játék vége", "End game"), { online.act(TableAction.End) }, icon = "x-circle")
                    }
                }
                TextLink(t("Kilépés", "Leave"), { online.leave() }, icon = "sign-out")
            }
        },
    ) {
        if (!state.online) Offline(language)
        if (!view.finished) RoomTwists(controller, room, count) { it[language] }
        val standings = view.finished || (view.resting && (view.scores.isNotEmpty() || view.teamScore != null))
        // Nobody can scroll a TV, so there the standings come first: a podium at the end, one line between rounds.
        if (standings && online.screenOnly) {
            if (view.finished && view.scores.isNotEmpty()) {
                Podium(view.players, view.scores, language)
            } else {
                Ranking(view.players, view.scores, view.teamScore, language)
            }
        }
        // A game without points would otherwise leave the TV empty.
        if (view.finished && online.screenOnly && view.scores.isEmpty()) {
            Shout("flag-checkered", t("Vége a játéknak", "Game over"))
        }
        // The TV is not told how long the fuse is, so the sign goes by the game.
        val bombLit = snapshot.game == "bomb" && !view.finished && !view.resting
        if (online.screenOnly && bombLit) BombSign()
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

        else -> TextLink(t("Nem várunk", "Skip waiting"), { send(TableAction.Close) }, icon = "clock")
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
        Scoreline(players, scores)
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
    if (teamScore != null) Headline("${t("Közös pont", "Team score")}: $teamScore")
    val ranking = players.sortedByDescending { scores[it.id] ?: 0 }
    ranking.forEachIndexed { place, player ->
        val lost = board.lostPoints[player.id] ?: 0
        val sips = board.sips[player.id] ?: 0
        val penalty = if (lost > 0) "−$lost" else t("$sips korty", plural(sips, "sip"))
        val score = scores[player.id] ?: 0
        ScoreRow(place + 1, player.name, "$score", player.light, leader = place == 0 && score > 0, note = penalty)
    }
}
