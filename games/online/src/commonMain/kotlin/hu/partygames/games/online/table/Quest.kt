package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.model.PlayerId

private const val QUESTS = 5
private const val TO_WIN = 3
private const val MAX_REJECTED = 5
private const val TWO_FAILS_FROM = 7
private const val TWO_FAILS_QUEST = 4

/** How many people each of the five quests takes, by the number of players. */
internal fun questSizes(players: Int): List<Int> = when (players) {
    5 -> listOf(2, 3, 2, 3, 3)
    6 -> listOf(2, 3, 4, 3, 4)
    7 -> listOf(2, 3, 3, 4, 4)
    else -> listOf(3, 4, 4, 5, 5)
}

/** In a big crew the fourth quest only fails with two saboteurs. */
private fun failsNeeded(players: Int, quest: Int) = if (players >= TWO_FAILS_FROM && quest == TWO_FAILS_QUEST) 2 else 1

data class QuestData(
    val traitors: Set<PlayerId>,
    /** Seat of the player who picks the team. */
    val leader: Int,
    val team: Set<PlayerId> = emptySet(),
    val rejected: Int = 0,
    val votes: Map<PlayerId, Boolean> = emptyMap(),
    val results: List<Boolean> = emptyList(),
    val sabotages: Int = 0,
) {
    val approved: Boolean get() = votes.values.count { it } * 2 > votes.size
    val decided: Boolean get() = results.count { it } == TO_WIN || results.count { !it } == TO_WIN
}

/**
 * Traitors, quest mode: the leader picks a team, everybody votes on it, the team secretly succeeds or
 * sabotages. Steps: "roles", "team", "approve", "votes", "quest", "result", "end"; "team", "approve" and
 * "votes" carry the number of the attempt.
 */
@Suppress("TooManyFunctions") // One function per hook of the template and per screen.
class TraitorsQuest : TableGame<QuestData>() {
    override val meta = meta("traitors-quest", TRAITORS_MIN, TRAITORS_MAX)
    override val rules = schema()

    private fun TableState<QuestData>.kind() = step.trimEnd { it.isDigit() }

    private fun TableState<QuestData>.leader() = players[data.leader % players.size]

    private fun TableState<QuestData>.size() = questSizes(players.size)[round - 1]

    override fun deal(context: SetupContext) =
        QuestData(drawTraitors(context).toSet(), context.random.nextInt(context.players.size)) to QUESTS

    override fun open(state: TableState<QuestData>, context: ReduceContext): Opening<QuestData> {
        if (state.round == 1) return Opening(state.data, "roles")
        val next = state.data.copy(leader = state.data.leader + 1, team = emptySet(), rejected = 0)
        return Opening(next, "team0")
    }

    override fun expected(state: TableState<QuestData>): Set<PlayerId> = when (state.kind()) {
        "roles", "approve" -> state.ids.toSet()
        "team" -> setOf(state.leader().id)
        "quest" -> state.data.team
        else -> emptySet()
    }

    override fun accepts(state: TableState<QuestData>, player: PlayerId, values: List<String>): Boolean =
        when (state.kind()) {
            "team" -> {
                val chosen = values.mapNotNull { value -> value.toIntOrNull()?.takeIf { it in state.ids.indices } }
                values.size == state.size() && chosen.distinct().size == state.size()
            }

            "approve" -> values.choice(2) != null

            "quest" -> values.choice(if (player in state.data.traitors) 2 else 1) != null

            else -> values.choice(1) != null
        }

    override fun resolve(state: TableState<QuestData>, context: ReduceContext): Transition<TableState<QuestData>> {
        val data = state.data
        return when (state.kind()) {
            "roles" -> state.copy(step = "team0").becomes()

            "team" -> {
                // A leader who was not waited for gets a team drawn for them.
                val team = state.inputs[state.leader().id]?.map { state.ids[it.toInt()] }
                    ?: state.ids.shuffled(context.random).take(state.size())
                state.copy(data = data.copy(team = team.toSet()), step = "approve${data.rejected}").becomes()
            }

            "approve" -> {
                val votes = state.inputs.mapValues { it.value.first() == "0" }
                state.copy(data = data.copy(votes = votes), step = "votes${data.rejected}").becomes()
            }

            else -> {
                val sabotages = state.inputs.values.count { it.first() == "1" }
                val success = sabotages < failsNeeded(state.players.size, state.round)
                val next = data.copy(results = data.results + success, sabotages = sabotages)
                state.copy(data = next, step = "result").becomes()
            }
        }
    }

    override fun proceed(state: TableState<QuestData>, context: ReduceContext): Transition<TableState<QuestData>>? {
        val data = state.data
        return when (state.kind()) {
            "votes" -> if (data.approved) state.copy(step = "quest").becomes() else reject(state)

            "result" -> if (data.decided) {
                state.sideWins(data, "end", data.traitors, data.results.count { it } == TO_WIN)
            } else {
                null
            }

            "end" -> state.copy(finished = true).becomes()

            else -> null
        }
    }

    private fun reject(state: TableState<QuestData>): Transition<TableState<QuestData>> {
        val rejected = state.data.rejected + 1
        val data = state.data.copy(rejected = rejected, leader = state.data.leader + 1, team = emptySet())
        return if (rejected >= MAX_REJECTED) {
            state.sideWins(data, "end", data.traitors, loyalWon = false)
        } else {
            state.copy(data = data, step = "team$rejected").becomes()
        }
    }

    private fun secretOf(state: TableState<QuestData>, player: PlayerId): List<LocalizedText> {
        val traitors = state.data.traitors
        if (player !in traitors) return listOf(text("Hűséges vagy.", "You are loyal."))
        val others = state.names(traitors - player)
        return listOf(text("Áruló vagy! Társaid: $others", "You are a traitor! With you: $others"))
    }

    private fun progress(state: TableState<QuestData>): LocalizedText {
        val results = state.data.results
        val sizes = questSizes(state.players.size)
        fun track(won: String, lost: String) = sizes.indices.joinToString(" · ") { index ->
            when (results.getOrNull(index)) {
                true -> won
                false -> lost
                null -> "${sizes[index]}"
            }
        }
        val rejected = "${state.data.rejected}/$MAX_REJECTED"
        return text(
            "Küldetések: ${track("siker", "bukás")}\nElutasított csapat: $rejected (ötnél az árulók nyernek)",
            "Quests: ${track("won", "lost")}\nTeams rejected: $rejected (at five the traitors win)",
        )
    }

    private fun picking(state: TableState<QuestData>, viewer: PlayerId?, view: TableView): TableView {
        val leader = state.leader()
        val size = state.size()
        return view.copy(
            title = text("${leader.name} csapatot választ", "${leader.name} picks a team"),
            info = text("$size ember kell a küldetésre.", "The quest takes $size people."),
            task = viewer?.takeIf { it == leader.id }?.let {
                Task.Pick(state.players.map { player -> same(player.name) }, count = size)
            },
        )
    }

    private fun quest(state: TableState<QuestData>, viewer: PlayerId?, view: TableView): TableView {
        val success = text("Siker", "Success")
        val options = if (viewer in state.data.traitors) {
            listOf(success, text("Szabotázs", "Sabotage"))
        } else {
            listOf(success)
        }
        return view.copy(
            title = text("Küldetés: ${state.names(state.data.team)}", "Quest: ${state.names(state.data.team)}"),
            info = text("A csapat titokban dönt.", "The team decides in secret."),
            task = viewer?.takeIf { it in state.data.team }?.let { Task.Pick(options) },
        )
    }

    private fun votes(state: TableState<QuestData>, view: TableView): TableView {
        val data = state.data
        val yes = data.votes.filterValues { it }.keys
        val no = data.votes.keys - yes
        val title = if (data.approved) {
            text("A csapat elindulhat", "The team may go")
        } else {
            text("A csapatot elutasították", "The team is rejected")
        }
        val lines = listOf(
            Line(text("Igen: ${state.names(yes).ifEmpty { "–" }}", "Yes: ${state.names(yes).ifEmpty { "–" }}")),
            Line(text("Nem: ${state.names(no).ifEmpty { "–" }}", "No: ${state.names(no).ifEmpty { "–" }}")),
        )
        return view.copy(title = title, board = lines)
    }

    private fun result(state: TableState<QuestData>, view: TableView): TableView {
        val count = state.data.sabotages
        return view.copy(
            title = if (state.data.results.last()) {
                text("Sikeres küldetés!", "The quest succeeds!")
            } else {
                text("Elbukott a küldetés!", "The quest fails!")
            },
            info = text("Szabotázs: $count. Beszéljétek meg!", "Sabotages: $count. Talk it over!"),
        )
    }

    override fun render(state: TableState<QuestData>, viewer: PlayerId?): TableView {
        val view = table(state).copy(secret = viewer?.let { secretOf(state, it) }.orEmpty(), status = progress(state))
        return when (state.kind()) {
            "roles" -> view.copy(title = text("Ki áruló?", "Who is a traitor?"), task = Ready)

            "team" -> picking(state, viewer, view)

            "approve" -> view.copy(
                title = text("Mehet ez a csapat?", "Does this team go?"),
                info = text(state.names(state.data.team), state.names(state.data.team)),
                task = Task.Pick(listOf(text("Igen", "Yes"), text("Nem", "No"))),
            )

            "votes" -> votes(state, view)

            "quest" -> quest(state, viewer, view)

            "result" -> result(state, view)

            else -> view.copy(
                title = winnerTitle(state.data.results.count { it } == TO_WIN),
                board = state.sides(state.data.traitors),
            )
        }
    }
}
