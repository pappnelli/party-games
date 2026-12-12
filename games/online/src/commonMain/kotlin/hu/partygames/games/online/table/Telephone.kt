package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.model.PlayerId

private const val MAX_STEPS = 7
private const val MAX_LINES = 300

/** How much of a chain the shared screen lists; a TV cannot scroll. */
private const val SHOWN = 3

/** One link of a chain: a sentence or a drawing. */
data class Link(val author: PlayerId, val sentence: String? = null, val art: List<Ink> = emptyList())

data class TelephoneData(val chains: List<List<Link>> = emptyList())

/**
 * Sentence, drawing, sentence, drawing… each by the next player, without seeing more than the link before.
 * Steps "write N" and "draw N", then "show C L" walks through every chain.
 */
@Suppress("TooManyFunctions") // One function per hook of the template.
class Telephone : TableGame<TelephoneData>() {
    override val meta = meta("telephone", 3, 12)
    override val rules = schema()

    override fun deal(context: SetupContext) = TelephoneData() to 1

    override fun open(state: TableState<TelephoneData>, context: ReduceContext) =
        Opening(TelephoneData(List(state.players.size) { emptyList() }), "write 0")

    private fun number(state: TableState<TelephoneData>) = state.step.split(' ')[1].toInt()

    private fun length(state: TableState<TelephoneData>) = minOf(state.players.size, MAX_STEPS)

    private fun showing(state: TableState<TelephoneData>) = state.step.startsWith("show")

    override fun expected(state: TableState<TelephoneData>): Set<PlayerId> =
        if (showing(state)) emptySet() else state.ids.toSet()

    /** The chain [player] works on in this step: it moves on by one player every time. */
    private fun chain(state: TableState<TelephoneData>, player: PlayerId) =
        (state.ids.indexOf(player) + number(state)) % state.players.size

    override fun pen(state: TableState<TelephoneData>, player: PlayerId) =
        if (state.step.startsWith("draw")) Pen(MAX_LINES) else null

    override fun accepts(state: TableState<TelephoneData>, player: PlayerId, values: List<String>): Boolean =
        if (state.step.startsWith("draw")) values == listOf(DONE) else values.firstOrNull()?.isNotBlank() == true

    override fun resolve(
        state: TableState<TelephoneData>,
        context: ReduceContext,
    ): Transition<TableState<TelephoneData>> {
        val drawn = state.step.startsWith("draw")
        val chains = state.data.chains.toMutableList()
        state.ids.forEach { player ->
            val index = chain(state, player)
            val link = if (drawn) {
                Link(player, art = state.sheets[player].orEmpty())
            } else {
                Link(player, sentence = state.inputs[player]?.first()?.trim() ?: "…")
            }
            chains[index] = chains[index] + link
        }
        val next = number(state) + 1
        val step = when {
            next >= length(state) -> "show 0 0"
            drawn -> "write $next"
            else -> "draw $next"
        }
        return state.copy(data = TelephoneData(chains), step = step).becomes()
    }

    override fun proceed(
        state: TableState<TelephoneData>,
        context: ReduceContext,
    ): Transition<TableState<TelephoneData>>? {
        val (chain, link) = state.step.split(' ').drop(1).map { it.toInt() }
        return when {
            link + 1 < state.data.chains[chain].size -> state.copy(step = "show $chain ${link + 1}").becomes()
            chain + 1 < state.data.chains.size -> state.copy(step = "show ${chain + 1} 0").becomes()
            else -> null
        }
    }

    override fun render(state: TableState<TelephoneData>, viewer: PlayerId?): TableView = when {
        showing(state) -> shown(state)
        state.step.startsWith("draw") -> drawing(state, viewer)
        else -> writing(state, viewer)
    }

    private fun title(state: TableState<TelephoneData>, title: LocalizedText) =
        table(state, title = title, info = same("${number(state) + 1}/${length(state)}"))

    private fun drawing(state: TableState<TelephoneData>, viewer: PlayerId?): TableView {
        val view = title(state, text("Rajzold le a mondatot!", "Draw the sentence!"))
        if (viewer == null) return view
        val sentence = state.data.chains[chain(state, viewer)].lastOrNull()?.sentence.orEmpty()
        return view.copy(secret = listOf(same(sentence)), task = Task.Draw(state.sheets[viewer].orEmpty()))
    }

    private fun writing(state: TableState<TelephoneData>, viewer: PlayerId?): TableView {
        val first = number(state) == 0
        val asked = if (first) {
            text("Írj egy lerajzolható mondatot!", "Write a sentence somebody can draw!")
        } else {
            text("Mit látsz a rajzon?", "What do you see?")
        }
        val view = title(state, asked)
        if (viewer == null) return view
        val before = state.data.chains[chain(state, viewer)].lastOrNull()?.takeUnless { first }
        val task = Task.Write(listOf(text("A mondatod", "Your sentence")))
        return view.copy(drawing = before?.let { Drawing(it.art) }, task = task)
    }

    private fun shown(state: TableState<TelephoneData>): TableView {
        val (chain, link) = state.step.split(' ').drop(1).map { it.toInt() }
        val links = state.data.chains[chain].take(link + 1)
        val board = links.takeLast(SHOWN).map { entry ->
            val said = entry.sentence?.let(::same) ?: text("🎨 rajz", "🎨 drawing")
            Line(said, listOf(same(state.name(entry.author))), strong = entry == links.last())
        }
        val art = links.lastOrNull { it.sentence == null }?.art
        val number = "${chain + 1}/${state.data.chains.size}"
        return table(state, title = text("$number. lánc", "Chain $number")).copy(
            board = board,
            drawing = art?.let { Drawing(it, replay = links.last().sentence == null) },
            chain = if (links.size == state.data.chains[chain].size) {
                links.map { ChainLink(it.sentence, it.art) }
            } else {
                emptyList()
            },
        )
    }
}
