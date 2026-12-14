package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.model.PlayerId

private const val QUESTS = 5
private const val TO_WIN = 3
private const val MAX_REJECTED = 5
private const val TWO_FAILS_FROM = 7
private const val TWO_FAILS_QUEST = 4

object QuestRules {
    const val SEER = "seer"
}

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
    /** The loyal player who knows the traitors, if that rule is on. */
    val seer: PlayerId? = null,
    /** The traitor who may still win by finding the seer. */
    val assassin: PlayerId? = null,
    val struck: PlayerId? = null,
) {
    val loyalWon: Boolean get() = results.count { it } == TO_WIN && (struck == null || struck != seer)
    val approved: Boolean get() = votes.values.count { it } * 2 > votes.size
    val decided: Boolean get() = results.count { it } == TO_WIN || results.count { !it } == TO_WIN
}

/**
 * Traitors, quest mode: the leader picks a team, everybody votes on it, the team secretly succeeds or
 * sabotages. Steps: "roles", "team", "approve", "votes", "quest", "result", "end"; "team", "approve" and
 * "votes" carry the number of the attempt. With the seer a last "assassin" step follows a loyal win.
 */
@Suppress("TooManyFunctions") // One function per hook of the template and per screen.
class TraitorsQuest : TableGame<QuestData>() {
    override val meta = meta("traitors-quest", TRAITORS_MIN, TRAITORS_MAX)
    override val rules = schema(RuleSetting.Toggle(QuestRules.SEER, false))

    private fun TableState<QuestData>.kind() = step.trimEnd { it.isDigit() }

    private fun TableState<QuestData>.leader() = players[data.leader % players.size]

    private fun TableState<QuestData>.size() = questSizes(players.size)[round - 1]

    override fun deal(context: SetupContext): Pair<QuestData, Int> {
        val traitors = drawTraitors(context)
        val data = QuestData(traitors.toSet(), context.random.nextInt(context.players.size))
        if (!context.rules.flag(QuestRules.SEER)) return data to QUESTS
        val loyal = context.players.map { it.id } - traitors.toSet()
        return data.copy(seer = loyal.random(context.random), assassin = traitors.random(context.random)) to QUESTS
    }

    /** Whom the assassin may name. */
    private fun TableState<QuestData>.suspects() = ids - data.traitors

    override fun open(state: TableState<QuestData>, context: ReduceContext): Opening<QuestData> {
        if (state.round == 1) return Opening(state.data, "roles")
        val next = state.data.copy(leader = state.data.leader + 1, team = emptySet(), rejected = 0)
        return Opening(next, "team0")
    }

    override fun expected(state: TableState<QuestData>): Set<PlayerId> = when (state.kind()) {
        "roles", "approve" -> state.ids.toSet()
        "team" -> setOf(state.leader().id)
        "quest" -> state.data.team
        "assassin" -> setOfNotNull(state.data.assassin)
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

            "assassin" -> values.choice(state.suspects().size) != null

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

            "assassin" -> {
                // An assassin who was not waited for names nobody.
                val struck = state.inputs[data.assassin]?.let { state.suspects()[it.first().toInt()] }
                val next = data.copy(struck = struck)
                state.sideWins(next, "end", data.traitors, next.loyalWon)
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
            "result" -> if (data.decided) finish(state) else null
            "end" -> state.copy(finished = true).becomes()
            else -> null
        }
    }

    private fun finish(state: TableState<QuestData>): Transition<TableState<QuestData>> {
        val data = state.data
        if (data.loyalWon && data.seer != null) return state.copy(step = "assassin").becomes()
        return state.sideWins(data, "end", data.traitors, data.loyalWon)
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

    private fun secretOf(state: TableState<QuestData>, player: PlayerId): List<LocalizedText> = when (player) {
        state.data.seer -> seerSecret(state)
        in state.data.traitors -> traitorSecret(state, player)
        else -> listOf(text("Hűséges vagy.", "You are loyal."))
    }

    private fun seerSecret(state: TableState<QuestData>): List<LocalizedText> {
        val names = state.names(state.data.traitors)
        return listOf(
            text("Te vagy a Látó. Az árulók: $names", "You are the Seer. The traitors: $names"),
            text("Segíts, de ne bukj le!", "Help, but do not get found out!"),
        )
    }

    private fun traitorSecret(state: TableState<QuestData>, player: PlayerId): List<LocalizedText> {
        val others = state.names(state.data.traitors - player)
        val team = text("Áruló vagy! Társaid: $others", "You are a traitor! With you: $others")
        val role = state.data.assassin?.let { assassin ->
            if (player == assassin) {
                text(
                    "Te vagy az orgyilkos: ha a többiek nyernének, a Látó megtalálásával még győzhettek.",
                    "You are the assassin: if they win, you can still take it by naming the Seer.",
                )
            } else {
                text("Az orgyilkos: ${state.name(assassin)}", "The assassin: ${state.name(assassin)}")
            }
        }
        return listOfNotNull(team, role)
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

    private fun striking(state: TableState<QuestData>, viewer: PlayerId?, view: TableView): TableView {
        val suspects = state.suspects().map { same(state.name(it)) }
        return view.copy(
            title = text("Az orgyilkos utolsó esélye", "The assassin's last chance"),
            info = text(
                "A küldetések sikerültek. Ha az orgyilkos eltalálja a Látót, mégis az árulók nyernek.",
                "The quests succeeded. If the assassin names the Seer, the traitors still win.",
            ),
            task = viewer?.takeIf { it == state.data.assassin }?.let { Task.Pick(suspects) },
        )
    }

    /** The sides, and what became of the seer. */
    private fun ending(state: TableState<QuestData>): List<Line> {
        val data = state.data
        val seer = data.seer?.let { Line(text("A Látó: ${state.name(it)}", "The Seer: ${state.name(it)}")) }
        val struck = data.struck?.let {
            Line(text("Az orgyilkos őt nevezte meg: ${state.name(it)}", "The assassin named ${state.name(it)}"))
        }
        return state.sides(data.traitors, data.loyalWon) + listOfNotNull(seer, struck)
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

            "assassin" -> striking(state, viewer, view)

            else -> view.copy(title = winnerTitle(state.data.loyalWon), board = ending(state))
        }
    }
}
