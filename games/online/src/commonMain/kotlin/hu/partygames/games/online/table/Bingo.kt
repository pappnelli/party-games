package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Grade
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.content.dealtEnough
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId

private const val SIDE = 4
private const val CELLS = SIDE * SIDE

/** In a big group the same person may sign at most this many squares of one card. */
private const val SIGNATURES = 2
private const val WIN_POINTS = 5

data class Request(val from: PlayerId, val cell: Int, val to: PlayerId)

data class BingoData(
    val cards: Map<PlayerId, List<LocalizedText>>,
    val signed: Map<PlayerId, Map<Int, PlayerId>> = emptyMap(),
    val requests: List<Request> = emptyList(),
    val winner: PlayerId? = null,
)

/** "Find someone who…": the person you name confirms it on their own phone. A full line wins. */
@Suppress("TooManyFunctions")
class Bingo(private val squares: List<Card>) : TableGame<BingoData>() {
    override val meta = meta("bingo", 3)
    override val rules = schema(Grade.steady)

    override fun deal(context: SetupContext): Pair<BingoData, Int> {
        val deck = squares.dealtEnough(context, CELLS)
        val cards = context.players.associate { player ->
            // Squares about the others' profile cards come first.
            val personal = context.facts.filterKeys { it != player.id }.values.flatMap { facts ->
                ProfileQuestions.mapNotNull { question ->
                    facts[question.key]?.let { question.find.fill("answer", it) }
                }
            }.distinct().shuffled(context.random).take(CELLS / 2)
            player.id to (personal + deck.shuffled(context.random).map { it.text }).take(CELLS).shuffled(context.random)
        }
        val full = cards.values.all { it.size == CELLS }
        return BingoData(cards) to if (full) 1 else 0
    }

    override fun open(state: TableState<BingoData>, context: ReduceContext) = Opening(state.data, "play")

    override fun expected(state: TableState<BingoData>): Set<PlayerId> =
        if (state.step == "play") state.ids.toSet() else emptySet()

    private fun others(state: TableState<BingoData>, player: PlayerId) = state.ids - player

    private fun lines() = (0 until SIDE).flatMap { i ->
        listOf((0 until SIDE).map { i * SIDE + it }, (0 until SIDE).map { it * SIDE + i })
    } + listOf((0 until SIDE).map { it * SIDE + it }, (0 until SIDE).map { it * SIDE + SIDE - 1 - it })

    override fun receive(
        state: TableState<BingoData>,
        send: TableAction.Send,
        context: ReduceContext,
    ): Transition<TableState<BingoData>> {
        val (kind, first, second) = send.values + listOf("", "", "")
        val index = first.toIntOrNull()
        return when {
            state.step != "play" || send.player !in state.ids || index == null -> Transition(state)
            kind == "cell" -> ask(state, send.player, index, second.toIntOrNull())
            kind == "answer" -> answer(state, send.player, index, second == "yes")
            else -> Transition(state)
        }
    }

    private fun ask(
        state: TableState<BingoData>,
        from: PlayerId,
        cell: Int,
        person: Int?,
    ): Transition<TableState<BingoData>> {
        val to = person?.let { others(state, from).getOrNull(it) }
        val signed = state.data.signed[from].orEmpty()
        val pending = state.data.requests.filter { it.from == from }
        val used = signed.values.count { it == to } + pending.count { it.to == to }
        val free = cell in 0 until CELLS && cell !in signed && pending.none { it.cell == cell }
        // Small groups need more signatures each, or no card could ever be filled.
        val people = state.players.size - 1
        val limit = maxOf(SIGNATURES, (CELLS + people - 1) / people)
        if (to == null || !free || used >= limit) return Transition(state)
        return state.copy(data = state.data.copy(requests = state.data.requests + Request(from, cell, to))).becomes()
    }

    private fun answer(
        state: TableState<BingoData>,
        to: PlayerId,
        index: Int,
        yes: Boolean,
    ): Transition<TableState<BingoData>> {
        val request = state.data.requests.filter { it.to == to }.getOrNull(index) ?: return Transition(state)
        val rest = state.data.copy(requests = state.data.requests - request)
        return if (yes) signed(state, rest, request) else state.copy(data = rest).becomes()
    }

    private fun signed(
        state: TableState<BingoData>,
        rest: BingoData,
        request: Request,
    ): Transition<TableState<BingoData>> {
        val mine = rest.signed[request.from].orEmpty() + (request.cell to request.to)
        val data = rest.copy(signed = rest.signed + (request.from to mine))
        return if (lines().any { line -> line.all { it in mine } }) {
            state.copy(data = data.copy(winner = request.from), step = "won")
                .plus(mapOf(request.from to WIN_POINTS))
                .becomes(penalties(state.ids - request.from, 1))
        } else {
            state.copy(data = data).becomes()
        }
    }

    /** The host stops the game: a point for every signed square. */
    override fun resolve(state: TableState<BingoData>, context: ReduceContext): Transition<TableState<BingoData>> =
        state.copy(step = "won")
            .plus(state.data.signed.mapValues { it.value.size })
            .becomes()

    override fun render(state: TableState<BingoData>, viewer: PlayerId?): TableView {
        val data = state.data
        val counts = state.ids.map { Line(same("${state.name(it)}: ${data.signed[it]?.size ?: 0}/$CELLS")) }
        val view = table(state, title = text("Ismerkedős bingó", "Icebreaker bingo")).copy(board = counts)
        val winner = data.winner?.let { state.name(it) }
        return when {
            state.step != "play" -> view.copy(info = winner?.let { text("BINGÓ: $it!", "BINGO: $it!") })

            viewer == null -> view

            else -> view.copy(
                info = text("Keress embert a mezőkhöz!", "Find a person for each square!"),
                task = card(state, viewer),
            )
        }
    }

    private fun card(state: TableState<BingoData>, player: PlayerId): Task.Bingo {
        val data = state.data
        return Task.Bingo(
            cells = data.cards.getValue(player).mapIndexed { index, square ->
                BingoCell(
                    square,
                    signedBy = data.signed[player]?.get(index)?.let { state.name(it) },
                    asked = data.requests.firstOrNull { it.from == player && it.cell == index }
                        ?.let { state.name(it.to) },
                )
            },
            people = others(state, player).map { state.name(it) },
            requests = data.requests.filter { it.to == player }.map { request ->
                val square = data.cards.getValue(request.from)[request.cell]
                val who = state.name(request.from)
                text("$who: igaz rád? ${square.hu}", "$who asks, is this you? ${square.en}")
            },
        )
    }
}
