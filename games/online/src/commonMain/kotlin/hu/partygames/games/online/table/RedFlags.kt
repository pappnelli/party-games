package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Heat
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.content.dealtEnough
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId

private const val GREEN_HAND = 4
private const val RED_HAND = 3
private const val TRAITS = 2

data class FlagData(
    val greens: List<Card>,
    val reds: List<Card>,
    val greenHands: Map<PlayerId, List<Card>> = emptyMap(),
    val redHands: Map<PlayerId, List<Card>> = emptyMap(),
    /** Builder to the partner they put together. */
    val partners: Map<PlayerId, List<Card>> = emptyMap(),
    /** Builder to the red flag their neighbour stuck on. */
    val flags: Map<PlayerId, Card> = emptyMap(),
    val chosen: PlayerId? = null,
)

/** Build a date from two good traits, add a red flag to your neighbour's, and the single one picks. */
class RedFlags(private val greens: List<Card>, private val reds: List<Card>) : TableGame<FlagData>() {
    override val meta = meta("red-flags", 3, 10)
    override val rules = schema(rounds(3, 5, 8, default = 5), Heat.setting)

    override fun deal(context: SetupContext): Pair<FlagData, Int> {
        val green = greens.dealtEnough(context, GREEN_HAND * context.players.size)
        val red = reds.dealtEnough(context, RED_HAND * context.players.size)
        val players = context.players.size
        val enough = green.size >= GREEN_HAND * players && red.size >= RED_HAND * players
        return FlagData(green, red) to if (enough) context.rules.number(TableRules.ROUNDS) else 0
    }

    private fun hands(deck: List<Card>, players: List<PlayerId>, size: Int, round: Int) =
        players.mapIndexed { seat, player ->
            val start = (round - 1) * players.size * size + seat * size
            player to (0 until size).map { deck[(start + it) % deck.size] }
        }.toMap()

    override fun open(state: TableState<FlagData>, context: ReduceContext) = Opening(
        state.data.copy(
            greenHands = hands(state.data.greens, state.ids, GREEN_HAND, state.round),
            redHands = hands(state.data.reds, state.ids, RED_HAND, state.round),
            partners = emptyMap(),
            flags = emptyMap(),
            chosen = null,
        ),
        "build",
    )

    private fun builders(state: TableState<FlagData>) = state.ids - state.turn.id

    override fun expected(state: TableState<FlagData>): Set<PlayerId> = when (state.step) {
        "build", "flag" -> builders(state).toSet()
        "choose" -> setOf(state.turn.id)
        else -> emptySet()
    }

    /** Whose partner [player] puts the flag on: the next builder round the table. */
    private fun neighbour(state: TableState<FlagData>, player: PlayerId): PlayerId {
        val builders = builders(state)
        return builders[(builders.indexOf(player) + 1) % builders.size]
    }

    private fun picked(values: List<String>) = values.mapNotNull { it.toIntOrNull() }.distinct()

    override fun accepts(state: TableState<FlagData>, player: PlayerId, values: List<String>): Boolean =
        when (state.step) {
            "build" -> picked(values).count { it in 0 until GREEN_HAND } == TRAITS
            "flag" -> values.choice(RED_HAND) != null
            else -> values.choice(builders(state).size) != null
        }

    override fun resolve(state: TableState<FlagData>, context: ReduceContext): Transition<TableState<FlagData>> {
        val data = state.data
        return when (state.step) {
            // Whoever did not choose in time gets the first cards of their hand.
            "build" -> {
                val partners = builders(state).associateWith { builder ->
                    val hand = data.greenHands.getValue(builder)
                    state.inputs[builder]?.let { picked(it).map { index -> hand[index] } } ?: hand.take(TRAITS)
                }
                state.copy(data = data.copy(partners = partners), step = "flag").becomes()
            }

            "flag" -> {
                val flags = builders(state).associate { giver ->
                    val index = state.inputs[giver]?.choice(RED_HAND) ?: 0
                    neighbour(state, giver) to data.redHands.getValue(giver)[index]
                }
                state.copy(data = data.copy(flags = flags), step = "choose").becomes()
            }

            else -> {
                val chosen = state.inputs[state.turn.id]?.choice(builders(state).size)?.let { builders(state)[it] }
                state.copy(data = data.copy(chosen = chosen), step = "reveal")
                    .plus(listOfNotNull(chosen).each(1))
                    .becomes(if (chosen == null) emptyList() else penalties(builders(state) - chosen, 1))
            }
        }
    }

    private fun partner(data: FlagData, builder: PlayerId): LocalizedText {
        val traits = data.partners[builder].orEmpty().map { it.text }
        val flag = data.flags[builder]?.text
        fun line(pick: (LocalizedText) -> String) =
            traits.joinToString(" + ", transform = pick) + (flag?.let { " … DE: ${pick(it)}" }.orEmpty())
        return LocalizedText(line { it.hu }, line { it.en }.replace(" … DE: ", " … BUT: "))
    }

    override fun render(state: TableState<FlagData>, viewer: PlayerId?): TableView {
        val data = state.data
        val single = state.turn.name
        val view = table(state, title = text("$single randit keres", "$single is looking for a date"))
        return when (state.step) {
            "build" -> view.copy(
                info = text(
                    "Rakj össze egy álompartnert 2 jó tulajdonságból!",
                    "Build a dream date from 2 good traits!",
                ),
                task = Task.Pick(data.greenHands[viewer].orEmpty().map { it.text }, TRAITS),
            )

            "flag" -> view.copy(
                info = text("Rakj vörös zászlót a szomszédod partnerére!", "Put a red flag on your neighbour's date!"),
                secret = viewer?.takeIf { it in builders(state) }
                    ?.let { listOf(partner(data, neighbour(state, it))) }.orEmpty(),
                task = Task.Pick(data.redHands[viewer].orEmpty().map { it.text }),
            )

            "choose" -> view.copy(
                info = text("$single választ…", "$single is choosing…"),
                task = Task.Pick(builders(state).map { partner(data, it) }),
                board = builders(state).map { Line(partner(data, it)) },
            )

            else -> view.copy(
                board = builders(state).map {
                    Line(partner(data, it), listOf(same(state.name(it))), strong = it == data.chosen)
                },
            )
        }
    }
}
