package hu.partygames.core.model

import kotlin.math.roundToInt
import kotlin.random.Random

/** Everybody's team by name, as evenly as it goes. */
fun drawTeams(names: List<String>, count: Int, random: Random): Map<String, Int> =
    names.shuffled(random).mapIndexed { index, name -> name to index % count }.toMap()

/** How a team that stays together for the evening stands. */
data class TeamResult(val team: Int, val names: List<String>, val points: Int)

/** The teams, best first. A smaller team's points are raised to the size of the largest, so that it is fair. */
fun Map<String, NightRecord>.teamStandings(teams: Map<String, Int>): List<TeamResult> {
    val members = teams.entries.groupBy({ it.value }, { it.key })
    val largest = members.values.maxOfOrNull { it.size } ?: return emptyList()
    return members.map { (team, names) ->
        val sum = names.sumOf { this[it]?.points ?: 0 }
        TeamResult(team, names, (sum.toFloat() * largest / names.size).roundToInt())
    }.sortedByDescending { it.points }
}
