package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Heat
import hu.partygames.core.content.ofHeat
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId
import kotlin.math.abs
import kotlin.math.roundToInt

private const val SCALE = 100
private const val EDGE = 5

/** Greatest distance that earns 4, 3 and 2 points. */
private val Zones = listOf(5 to 4, 12 to 3, 20 to 2)

data class DialData(val deck: List<Card>, val target: Int = 50, val clue: String = "", val guess: Int? = null)

/** Frequency on several phones: everyone turns their own dial, the average counts. */
class DialNet(private val spectra: List<Card>) : TableGame<DialData>() {
    override val meta = meta("frequency", 2)
    override fun swap(state: TableState<DialData>, context: ReduceContext): DialData? {
        val cards = state.data.deck.swapped(state.round)?.takeIf { state.step == "clue" } ?: return null
        return state.data.copy(deck = cards)
    }
    override val rules = schema(
        rounds(5, 8, 12, default = 8),
        RuleSetting.Choice(
            Heat.KEY,
            listOf(Heat.AS_PARTY, Heat.LIGHT, Heat.PERSONAL, Heat.SPICY),
            default = Heat.AS_PARTY,
        ),
    )

    override fun deal(context: SetupContext): Pair<DialData, Int> {
        val deck = spectra.shuffledFor(context).ofHeat(context.rules.number(Heat.KEY))
        return DialData(deck) to minOf(context.rules.number(TableRules.ROUNDS), deck.size)
    }

    override fun open(state: TableState<DialData>, context: ReduceContext) = Opening(
        state.data.copy(target = context.random.nextInt(EDGE, SCALE - EDGE + 1), clue = "", guess = null),
        "clue",
    )

    override fun expected(state: TableState<DialData>): Set<PlayerId> = when (state.step) {
        "clue" -> setOf(state.turn.id)
        "guess" -> state.ids.toSet() - state.turn.id
        else -> emptySet()
    }

    override fun accepts(state: TableState<DialData>, player: PlayerId, values: List<String>): Boolean =
        if (state.step == "clue") {
            values.firstOrNull()?.isNotBlank() == true
        } else {
            values.firstOrNull()?.toIntOrNull() in 0..SCALE
        }

    override fun resolve(state: TableState<DialData>, context: ReduceContext): Transition<TableState<DialData>> {
        if (state.step == "clue") {
            val clue = state.inputs[state.turn.id]?.first()?.trim().orEmpty()
            return state.copy(data = state.data.copy(clue = clue), step = "guess").becomes()
        }
        val guesses = state.inputs.values.map { it.first().toInt() }
        val guess = if (guesses.isEmpty()) null else guesses.average().roundToInt()
        val points = guess?.let { value ->
            Zones.firstOrNull { abs(value - state.data.target) <= it.first }?.second
        } ?: 0
        return state.copy(
            data = state.data.copy(guess = guess),
            step = "reveal",
            teamScore = (state.teamScore ?: 0) + points,
        ).becomes(if (points == 0) penalties(state.ids, 1) else emptyList())
    }

    override fun render(state: TableState<DialData>, viewer: PlayerId?): TableView {
        val ends = state.data.deck.of(state.round).parts()
        val scale = text("0 = ${ends[0].hu} · 100 = ${ends[1].hu}", "0 = ${ends[0].en} · 100 = ${ends[1].en}")
        val psychic = state.turn.name
        val view = table(state, title = scale)
        return when (state.step) {
            "clue" -> view.copy(
                info = text("$psychic ad kulcsszót.", "$psychic gives a clue."),
                secret = if (viewer == state.turn.id) {
                    listOf(text("A cél: ${state.data.target}", "The target: ${state.data.target}"))
                } else {
                    emptyList()
                },
                task = Task.Write(listOf(text("Kulcsszó", "Clue")), maxLength = 40),
            )

            "guess" -> view.copy(
                info = text("Kulcsszó: ${state.data.clue}", "Clue: ${state.data.clue}"),
                task = Task.Rate(0, SCALE),
            )

            else -> view.copy(
                info = text("Kulcsszó: ${state.data.clue}", "Clue: ${state.data.clue}"),
                board = listOf(
                    Line(text("Cél: ${state.data.target}", "Target: ${state.data.target}"), strong = true),
                    Line(text("A tippetek: ${state.data.guess ?: "-"}", "Your guess: ${state.data.guess ?: "-"}")),
                ),
            )
        }
    }
}
