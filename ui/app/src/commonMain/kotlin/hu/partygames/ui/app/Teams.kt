package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.NightRecord
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.core.model.drawTeams
import hu.partygames.core.model.teamStandings
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.LinkRow
import hu.partygames.ui.designsystem.Notice
import hu.partygames.ui.designsystem.ScoreRow
import hu.partygames.ui.designsystem.Segmented
import hu.partygames.ui.designsystem.SettingGroup
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink
import hu.partygames.ui.designsystem.ToggleCard
import kotlin.random.Random

/** The games played in teams, with how many a team needs. */
internal val TeamGames = mapOf("activity" to 2, "cup-night" to 1)
private const val MOST_TEAMS = 4

private val TeamNames = listOf(
    LocalizedText("Rózsaszín", "Pink"),
    LocalizedText("Kék", "Blue"),
    LocalizedText("Arany", "Gold"),
    LocalizedText("Zöld", "Green"),
)

private fun Map<String, Int>.among(players: List<Player>) = filterKeys { name -> players.any { it.name == name } }

/** The teams agreed on for the next game: its own ones, or else those of the evening. */
private fun AppController.agreed() = (evening.teamsOnce ?: evening.teams).among(players)

private fun Map<String, Int>.playable(game: String, players: List<Player>): Boolean {
    val sizes = values.groupingBy { it }.eachCount().values
    return size == players.size && sizes.size > 1 && sizes.all { it >= (TeamGames[game] ?: 1) }
}

/** The teams by seats, or nothing when the game should draw them: none agreed, or somebody is missing from one. */
internal fun AppController.teamsOf(game: String): List<List<PlayerId>> {
    val teams = agreed()
    if (game !in TeamGames || !teams.playable(game, players)) return emptyList()
    return players.groupBy { teams.getValue(it.name) }.toList().sortedBy { it.first }.map { (_, side) ->
        side.map { it.id }
    }
}

/** On the setup page of a team game: drawn by the app, or put together here. */
@Composable
internal fun TeamsForGame(controller: AppController) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[controller.language]
    val evening = controller.evening
    val players = controller.players
    val teams = controller.agreed()
    var open by remember { mutableStateOf(false) }
    val count = teams.values.toSet().size
    LinkRow(
        t("Csapatok", "Teams"),
        { open = !open },
        if (count > 1) t("$count csapat", "$count teams") else t("az app sorsol", "drawn by the app"),
    )
    if (count > 1 && !teams.playable(controller.game.id, players)) {
        Notice(t("Így nem jön ki, ezért az app sorsol csapatokat.", "This does not work out, so the app draws teams."))
    }
    if (!open) return
    TeamEditor(controller, players, teams, t("Sorsolás", "Draw")) { evening.teamsOnce = it }
    val kept = evening.teamsOnce == null || evening.teamsOnce == evening.teams
    if (count > 1) {
        ToggleCard(t("Végig ezek a csapatok", "The same teams throughout"), kept && evening.teams.isNotEmpty(), {
            // Turning it off leaves these teams for this game, but the evening has none any more.
            evening.teamsOnce = teams
            evening.teams = if (it) teams else emptyMap()
        })
    }
}

/** On the pages of the evening: teams that stay together, whatever is played. */
@Composable
internal fun TeamsForEvening(controller: AppController) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[controller.language]
    val teams = controller.evening.teams.among(controller.company)
    var open by remember { mutableStateOf(false) }
    val count = teams.values.toSet().size
    if (controller.company.size <= 2) return
    LinkRow(
        t("Csapatok", "Teams"),
        { open = !open },
        if (count > 1) t("$count csapat", "$count teams") else t("mindenki magáért", "all for themselves"),
    )
    if (!open) return
    TeamEditor(controller, controller.company, teams, t("Nincs", "None")) { controller.evening.teams = it }
}

/** How many teams, then a tap on somebody moves them on to the next one. */
@Composable
private fun TeamEditor(
    controller: AppController,
    people: List<Player>,
    teams: Map<String, Int>,
    none: String,
    onChange: (Map<String, Int>) -> Unit,
) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[controller.language]
    val names = people.map { it.name }
    val most = minOf(MOST_TEAMS, people.size)
    val options = listOf(none) + (2..most).map { "$it" }
    val count = teams.values.toSet().size
    Segmented(options, if (count > 1) count - 1 else 0) {
        onChange(if (it == 0) emptyMap() else drawTeams(names, it + 1, Random))
    }
    if (count < 2) return
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        val size = maxOf(count, teams.values.max() + 1)
        PeopleRow(
            t("Koppints valakire, és átül a másik csapatba.", "Tap somebody to move them to another team."),
            // Those of a team stand together.
            people.sortedBy { teams[it.name] ?: size },
            { it.name in teams },
            { TEAM_COLORS[teams[it.name] ?: 0] },
        ) { onChange(teams + (it.name to ((teams[it.name] ?: -1) + 1) % size)) }
        Row(Modifier.fillMaxWidth()) {
            TextLink(t("Keverjük újra", "Draw again"), { onChange(drawTeams(names, size, Random)) }, icon = "shuffle")
        }
    }
}

/** The teams of the evening with the points of their members put together. */
@Composable
internal fun TeamTable(controller: AppController, night: Map<String, NightRecord>, teams: Map<String, Int>) {
    val standings = night.teamStandings(teams)
    if (standings.size < 2) return
    Caption(LocalizedText("Csapatok", "Teams")[controller.language])
    SettingGroup {
        standings.forEachIndexed { index, team ->
            ScoreRow(
                place = index + 1,
                name = TeamNames[team.team][controller.language],
                points = "${team.points}",
                light = TEAM_COLORS[team.team],
                leader = index == 0 && team.points > standings[1].points,
                note = team.names.joinToString(),
            )
        }
    }
}
