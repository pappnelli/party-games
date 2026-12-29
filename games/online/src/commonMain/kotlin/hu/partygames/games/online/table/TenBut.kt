package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Heat
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.Bracket
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId
import kotlin.math.abs
import kotlin.math.roundToInt

private const val LOW = 0
private const val HIGH = 10
private const val CLOSE = 1.0

object TenRules {
    const val FINAL = "final"
}

data class TenData(
    val ideas: List<Card>,
    val flaw: String = "",
    /** The score the writer has to aim at, told to nobody else. */
    val number: Int = 0,
    val ratings: Map<PlayerId, Int> = emptyMap(),
    /** Every "but…" of the game, for the final. */
    val flaws: List<Nomination> = emptyList(),
    val withFinal: Boolean = false,
    val bracket: Bracket<Int> = Bracket(emptyList()),
    val matches: Int = 0,
)

/**
 * "A ten, but…": one player gets a secret number and writes or says a catch worth that much, the others rate
 * it; the closest to the number scores, and so does the writer if the average came close. With a final
 * the catches then meet one against one. Steps "write", "rate", "reveal", "match:N", "result:N", "champion".
 */
@Suppress("TooManyFunctions") // One function per hook of the template.
class TenBut(private val ideas: List<Card>) : TableGame<TenData>() {
    override val meta = meta("ten-but", 3)
    override fun swap(state: TableState<TenData>, context: ReduceContext): TenData? {
        val cards = state.data.ideas.swapped(state.round)?.takeIf { state.step == "write" } ?: return null
        return state.data.copy(ideas = cards)
    }

    override val rules = schema(rounds(5, 8, 12, default = 8), RuleSetting.Toggle(TenRules.FINAL, false), Heat.setting)

    override fun deal(context: SetupContext): Pair<TenData, Int> {
        val deck = ideas.dealt(context, context.rules.number(TableRules.ROUNDS))
        return TenData(deck, withFinal = context.rules.flag(TenRules.FINAL)) to
            if (deck.isEmpty()) 0 else context.rules.number(TableRules.ROUNDS)
    }

    override fun open(state: TableState<TenData>, context: ReduceContext) =
        Opening(state.data.copy(flaw = "", number = context.random.nextInt(HIGH + 1), ratings = emptyMap()), "write")

    private fun TableState<TenData>.kind() = step.substringBefore(':')

    override fun expected(state: TableState<TenData>): Set<PlayerId> = when (state.kind()) {
        "write" -> setOf(state.turn.id)
        "rate" -> state.ids.toSet() - state.turn.id
        "match" -> state.ids.toSet()
        else -> emptySet()
    }

    override fun accepts(state: TableState<TenData>, player: PlayerId, values: List<String>): Boolean =
        when (state.kind()) {
            "write" -> values.firstOrNull()?.isNotBlank() == true
            "match" -> values.choice(2) != null
            else -> values.firstOrNull()?.toIntOrNull() in LOW..HIGH
        }

    override fun resolve(state: TableState<TenData>, context: ReduceContext): Transition<TableState<TenData>> =
        when (state.kind()) {
            "match" -> decide(state, context)
            "write" -> collect(state)
            else -> score(state)
        }

    private fun collect(state: TableState<TenData>): Transition<TableState<TenData>> {
        // Nobody wrote anything: the idea shown on screen is used.
        val typed = state.inputs[state.turn.id]?.first()?.trim() ?: state.data.ideas.of(state.round).text.hu
        val flaw = if (typed == SPOKEN) "amit ${state.turn.name} mondott" else typed
        val flaws = state.data.flaws + Nomination(state.turn.id, flaw)
        return state.copy(data = state.data.copy(flaw = flaw, flaws = flaws), step = "rate").becomes()
    }

    private fun score(state: TableState<TenData>): Transition<TableState<TenData>> {
        val ratings = state.inputs.mapValues { it.value.first().toInt() }
        val number = state.data.number
        val distance = ratings.mapValues { abs(it.value - number) }
        val closest = distance.filterValues { it == distance.values.minOrNull() }.keys
        val farthest = distance.filterValues { it == distance.values.maxOrNull() }.keys - closest
        val aimed = ratings.isNotEmpty() && abs(ratings.values.average() - number) <= CLOSE
        val points = closest.each(1) + if (aimed) mapOf(state.turn.id to 1) else emptyMap()
        return state.copy(data = state.data.copy(ratings = ratings), step = "reveal")
            .plus(points)
            .becomes(penalties(farthest, 1))
    }

    private fun decide(state: TableState<TenData>, context: ReduceContext): Transition<TableState<TenData>> {
        val match = state.data.bracket.match!!
        val first = state.inputs.values.count { it.first() == "0" }
        val second = state.inputs.size - first
        val left = first > second || (first == second && context.random.nextBoolean())
        val winner = if (left) match.first else match.second
        val data = state.data.copy(bracket = state.data.bracket.winner(winner), matches = state.data.matches + 1)
        return state.copy(data = data, step = "result:${data.matches}").becomes()
    }

    override fun proceed(state: TableState<TenData>, context: ReduceContext): Transition<TableState<TenData>>? {
        val data = state.data
        val finalDue = data.withFinal && state.round == state.totalRounds && data.flaws.size > 1
        val champion = data.bracket.champion
        return when {
            state.step == "reveal" && finalDue -> {
                val drawn = data.flaws.indices.shuffled(context.random)
                state.copy(data = data.copy(bracket = Bracket(drawn)), step = "match:0").becomes()
            }

            state.kind() != "result" -> null

            champion == null -> state.copy(step = "match:${data.matches}").becomes()

            else -> state.copy(step = "champion").plus(mapOf(data.flaws[champion].author to 2)).becomes()
        }
    }

    private fun knockout(state: TableState<TenData>, viewer: PlayerId?): TableView {
        val data = state.data
        fun flaw(index: Int) = same("10/10 … ${data.flaws[index].answer}")
        val view = table(state, title = text("Döntő: melyik a jobb?", "Final: which one is better?"))
        val match = data.bracket.match
        val champion = data.bracket.champion
        return when {
            state.kind() == "match" && match != null -> {
                val options = listOf(flaw(match.first), flaw(match.second))
                view.copy(task = viewer?.let { Task.Pick(options) }, board = options.map { Line(it) })
            }

            champion != null && state.step == "champion" -> {
                val author = state.name(data.flaws[champion].author)
                table(state, title = text("A bajnok", "The champion"))
                    .copy(board = listOf(Line(flaw(champion), listOf(same(author)), strong = true)))
            }

            else -> table(state, title = text("Megvan a továbbjutó!", "One goes through!"))
        }
    }

    override fun render(state: TableState<TenData>, viewer: PlayerId?): TableView {
        if (state.kind() in setOf("match", "result", "champion")) return knockout(state, viewer)
        val author = state.turn.name
        val idea = state.data.ideas.of(state.round).text
        val view = table(state, title = same("10/10 … ${state.data.flaw}"))
        return when (state.step) {
            "write" -> view.copy(
                title = text("Tízes, de…", "A ten, but…"),
                info = text("$author írja vagy mondja a „de…” részt.", "$author writes or says the “but…”."),
                secret = if (viewer == state.turn.id) {
                    val number = state.data.number
                    listOf(
                        text("A számod: $number / $HIGH. Ennyit érjen!", "Your number: $number / $HIGH. Aim for it!"),
                        text("Ötlet: ${idea.hu}", "Idea: ${idea.en}"),
                    )
                } else {
                    emptyList()
                },
                task = Task.Write(listOf(text("…de", "…but")), spoken = true),
            )

            "rate" -> view.copy(
                info = text("Hányast adsz így?", "What is the score now?"),
                task = Task.Rate(LOW, HIGH),
            )

            else -> {
                val ratings = state.data.ratings
                val average = if (ratings.isEmpty()) 0 else ratings.values.average().roundToInt()
                view.copy(
                    info = text(
                        "Cél: ${state.data.number} · átlag: $average",
                        "Target: ${state.data.number} · average: $average",
                    ),
                    board = ratings.entries.sortedByDescending { it.value }
                        .map {
                            Line(same("${state.name(it.key)}: ${it.value}"), strong = it.value == state.data.number)
                        },
                )
            }
        }
    }
}
