package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Grade
import hu.partygames.core.content.Heat
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId

private const val AGREE = 2

data class ProvokeData(
    val deck: List<Card>,
    val seconds: Int,
    val agree: Map<PlayerId, Int> = emptyMap(),
    val wound: Set<PlayerId> = emptySet(),
    val best: Set<PlayerId> = emptySet(),
)

/** One player argues a divisive statement, then three quick votes. */
class ProvocateurNet(private val cards: List<Card>) : TableGame<ProvokeData>() {
    override val meta = meta("provocateur", 3)
    override fun swap(state: TableState<ProvokeData>, context: ReduceContext): ProvokeData? {
        val cards = state.data.deck.swapped(state.round)?.takeIf { state.step == "debate" } ?: return null
        return state.data.copy(deck = cards)
    }
    override val rules = schema(
        rounds(3, 5, 8, default = 5),
        RuleSetting.Choice(TableRules.SECONDS, listOf(60, 90, 180), 90),
        Heat.setting,
    )

    override fun deal(context: SetupContext): Pair<ProvokeData, Int> {
        val deck = cards.dealt(context, context.rules.number(TableRules.ROUNDS))
        return ProvokeData(deck, context.rules.number(TableRules.SECONDS)) to
            minOf(context.rules.number(TableRules.ROUNDS), deck.size)
    }

    override fun open(state: TableState<ProvokeData>, context: ReduceContext) =
        Opening(state.data.copy(agree = emptyMap(), wound = emptySet(), best = emptySet()), "debate")

    override fun expected(state: TableState<ProvokeData>): Set<PlayerId> = when (state.step) {
        "agree", "wound", "best" -> state.ids.toSet()
        else -> emptySet()
    }

    override fun proceed(state: TableState<ProvokeData>, context: ReduceContext) =
        if (state.step == "debate") state.copy(step = "agree").becomes() else null

    override fun accepts(state: TableState<ProvokeData>, player: PlayerId, values: List<String>): Boolean =
        values.choice(if (state.step == "agree") AGREE else state.players.size) != null

    private fun chosen(state: TableState<ProvokeData>) =
        state.inputs.values.map { state.ids[it.first().toInt()] }.mostChosen()

    override fun resolve(state: TableState<ProvokeData>, context: ReduceContext): Transition<TableState<ProvokeData>> =
        when (state.step) {
            "agree" -> {
                val agree = state.inputs.mapValues { it.value.first().toInt() }
                state.copy(data = state.data.copy(agree = agree), step = "wound").becomes()
            }

            "wound" -> state.copy(data = state.data.copy(wound = chosen(state)), step = "best").becomes()

            else -> {
                val best = chosen(state)
                // Winding somebody up is the provocateur's job.
                val points = best.each(1) + if (state.data.wound.any { it != state.turn.id }) {
                    mapOf(state.turn.id to 1)
                } else {
                    emptyMap()
                }
                state.copy(data = state.data.copy(best = best), step = "reveal")
                    .plus(points)
                    .becomes(penalties(state.data.wound - state.turn.id, 1))
            }
        }

    override fun render(state: TableState<ProvokeData>, viewer: PlayerId?): TableView {
        val provocateur = state.turn.name
        val view = table(state, title = state.data.deck.of(state.round).text)
        return when (state.step) {
            "debate" -> view.copy(
                info = text("$provocateur a provokátor. Vita!", "$provocateur is the provocateur. Debate!"),
                secret = if (viewer == state.turn.id) {
                    listOf(text("Védd az állítást, akármit gondolsz!", "Defend it, whatever you think!"))
                } else {
                    emptyList()
                },
                seconds = state.data.seconds,
            )

            "agree" -> view.copy(
                info = text("Egyetértesz?", "Do you agree?"),
                task = Task.Pick(listOf(text("Igen", "Yes"), text("Nem", "No"))),
            )

            "wound", "best" -> view.copy(
                info = if (state.step == "wound") {
                    text("Kit húzott fel legjobban?", "Who got wound up the most?")
                } else {
                    text("Ki érvelt a legjobban?", "Who argued best?")
                },
                task = Task.Pick(state.players.map { same(it.name) }),
            )

            else -> {
                val yes = state.data.agree.values.count { it == 0 }
                val no = state.data.agree.size - yes
                view.copy(
                    board = listOf(
                        Line(text("Egyetért: $yes · Nem: $no", "Agree: $yes · Disagree: $no")),
                        Line(
                            text(
                                "Felhúzta: ${state.names(state.data.wound)}",
                                "Wound up: ${state.names(state.data.wound)}",
                            ),
                        ),
                        Line(
                            text(
                                "Legjobb érvelő: ${state.names(state.data.best)}",
                                "Best: ${state.names(state.data.best)}",
                            ),
                            strong = true,
                        ),
                    ),
                )
            }
        }
    }
}

data class BoatData(
    val scenarios: List<Card>,
    val deck: List<Card>,
    val seconds: Int,
    val roles: Map<PlayerId, Card> = emptyMap(),
    val saved: Set<PlayerId> = emptySet(),
)

/** Everyone gets a role and pleads for the last seat, then votes anonymously. */
class LifeboatNet(private val cards: List<Card>) : TableGame<BoatData>() {
    override val meta = meta("lifeboat", 3, 12)
    override fun swap(state: TableState<BoatData>, context: ReduceContext): BoatData? {
        val cards = state.data.scenarios.swapped(state.round)?.takeIf { state.step == "speech0" } ?: return null
        return state.data.copy(scenarios = cards)
    }
    override val rules = schema(
        rounds(1, 3, 5, default = 3),
        RuleSetting.Choice(TableRules.SECONDS, listOf(20, 30, 60), 30),
        Grade.steady,
    )

    override fun deal(context: SetupContext): Pair<BoatData, Int> {
        val (scenarios, roles) = cards.dealt(context, context.rules.number(TableRules.ROUNDS)).partition {
            "scenario" in
                it.tags
        }
        val enough = scenarios.isNotEmpty() && roles.size >= context.players.size
        return BoatData(scenarios, roles, context.rules.number(TableRules.SECONDS)) to
            if (enough) context.rules.number(TableRules.ROUNDS) else 0
    }

    override fun open(state: TableState<BoatData>, context: ReduceContext): Opening<BoatData> {
        val roles = state.ids.zip(state.data.deck.shuffled(context.random)).toMap()
        return Opening(state.data.copy(roles = roles, saved = emptySet()), "speech0")
    }

    private fun speaker(state: TableState<BoatData>) = state.step.removePrefix("speech").toIntOrNull()

    override fun expected(state: TableState<BoatData>): Set<PlayerId> =
        if (state.step == "vote") state.ids.toSet() else emptySet()

    override fun proceed(state: TableState<BoatData>, context: ReduceContext): Transition<TableState<BoatData>>? =
        speaker(state)?.let { index ->
            state.copy(step = if (index + 1 < state.players.size) "speech${index + 1}" else "vote").becomes()
        }

    private fun others(state: TableState<BoatData>, voter: PlayerId) = state.ids - voter

    override fun accepts(state: TableState<BoatData>, player: PlayerId, values: List<String>): Boolean =
        values.choice(state.players.size - 1) != null

    override fun resolve(state: TableState<BoatData>, context: ReduceContext): Transition<TableState<BoatData>> {
        val saved = state.inputs.map { (voter, values) -> others(state, voter)[values.first().toInt()] }.mostChosen()
        return state.copy(data = state.data.copy(saved = saved), step = "reveal")
            .plus(saved.each(1))
            .becomes(if (saved.isEmpty()) emptyList() else penalties(state.ids - saved, 1))
    }

    private fun line(state: TableState<BoatData>, player: PlayerId, strong: Boolean = false): Line {
        val role = state.data.roles.getValue(player).text
        val name = state.name(player)
        return Line(text("$name: ${role.hu}", "$name: ${role.en}"), strong = strong)
    }

    override fun render(state: TableState<BoatData>, viewer: PlayerId?): TableView {
        val view = table(state, title = state.data.scenarios.of(state.round).text)
        val index = speaker(state)
        return when {
            index != null -> view.copy(
                info = text("${state.players[index].name} beszél!", "${state.players[index].name} is speaking!"),
                board = state.ids.mapIndexed { seat, player -> line(state, player, strong = seat == index) },
                seconds = state.data.seconds,
            )

            state.step == "vote" -> view.copy(
                info = text("Kit mentesz meg?", "Who do you save?"),
                task = viewer?.let { voter -> Task.Pick(others(state, voter).map { line(state, it).text }) },
                board = state.ids.map { line(state, it) },
            )

            else -> view.copy(
                info = text("Megmenekült: ${state.names(state.data.saved)}", "Saved: ${state.names(state.data.saved)}"),
                board = state.ids.map { line(state, it, strong = it in state.data.saved) },
            )
        }
    }
}
