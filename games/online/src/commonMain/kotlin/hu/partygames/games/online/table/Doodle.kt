package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Grade
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId
import hu.partygames.core.text.WordKey

/** A title offered for a drawing; [author] is null for the real one. */
data class Title(val author: PlayerId?, val text: LocalizedText)

data class DoodleData(
    val deck: List<Card>,
    val prompts: Map<PlayerId, LocalizedText> = emptyMap(),
    val art: Map<PlayerId, List<Ink>> = emptyMap(),
    val order: List<PlayerId> = emptyList(),
    val titles: List<Title> = emptyList(),
    val votes: Map<PlayerId, Title> = emptyMap(),
)

/**
 * Everyone draws an odd prompt; then the drawings come up one by one, the others invent titles for them and
 * try to pick the real one among the inventions.
 */
@Suppress("TooManyFunctions") // One function per hook of the template.
class DoodleDuel(private val cards: List<Card>) : TableGame<DoodleData>() {
    override val meta = meta("doodle-duel", 3, 12)
    override fun swap(state: TableState<DoodleData>, context: ReduceContext): DoodleData? {
        val cards = state.data.deck.swapped(state.round)?.takeIf { state.step == "draw" } ?: return null
        return reopened(state, state.data.copy(deck = cards), context)
    }

    override val rules = schema(rounds(1, 2, 3, default = 1), Grade.setting)

    override fun deal(context: SetupContext): Pair<DoodleData, Int> {
        val deck = cards.dealt(context, context.rules.number(TableRules.ROUNDS) * context.players.size)
        return DoodleData(deck) to if (deck.isEmpty()) 0 else context.rules.number(TableRules.ROUNDS)
    }

    override fun open(state: TableState<DoodleData>, context: ReduceContext): Opening<DoodleData> {
        val first = (state.round - 1) * state.players.size
        val prompts = state.ids.mapIndexed { index, id -> id to state.data.deck.of(first + index + 1).text }
        return Opening(DoodleData(state.data.deck, prompts.toMap()), "draw")
    }

    private fun artist(state: TableState<DoodleData>) = state.data.order[state.step.substringAfter(' ').toInt()]

    override fun expected(state: TableState<DoodleData>): Set<PlayerId> = when {
        state.step == "draw" -> state.ids.toSet()
        state.step.startsWith("title") || state.step.startsWith("vote") -> state.ids.toSet() - artist(state)
        else -> emptySet()
    }

    override fun pen(state: TableState<DoodleData>, player: PlayerId) = if (state.step == "draw") Pen(LINES) else null

    private fun choices(state: TableState<DoodleData>, voter: PlayerId) = state.data.titles.filter {
        it.author != voter
    }

    override fun accepts(state: TableState<DoodleData>, player: PlayerId, values: List<String>): Boolean = when {
        state.step == "draw" -> values == listOf(DONE)
        state.step.startsWith("title") -> values.firstOrNull()?.isNotBlank() == true
        else -> values.choice(choices(state, player).size) != null
    }

    override fun resolve(state: TableState<DoodleData>, context: ReduceContext) =
        when (state.step.substringBefore(' ')) {
            "draw" -> collect(state, context)
            "title" -> offer(state, context)
            else -> count(state)
        }

    private fun collect(state: TableState<DoodleData>, context: ReduceContext): Transition<TableState<DoodleData>> {
        val art = state.sheets.filterValues { it.isNotEmpty() }
        val data = state.data.copy(art = art, order = art.keys.shuffled(context.random))
        return state.copy(data = data, step = if (art.isEmpty()) "nothing" else "title 0").becomes()
    }

    private fun offer(state: TableState<DoodleData>, context: ReduceContext): Transition<TableState<DoodleData>> {
        val truth = state.data.prompts.getValue(artist(state))
        val real = setOf(WordKey.of(truth.hu), WordKey.of(truth.en))
        val invented = state.inputs.entries
            .map { (author, values) -> Title(author, same(values.first().trim())) }
            .distinctBy { WordKey.of(it.text.hu) }
            .filter { WordKey.of(it.text.hu) !in real }
        val titles = (invented + Title(null, truth)).shuffled(context.random)
        val step = "vote ${state.step.substringAfter(' ')}"
        return state.copy(data = state.data.copy(titles = titles), step = step).becomes()
    }

    private fun count(state: TableState<DoodleData>): Transition<TableState<DoodleData>> {
        val votes = state.inputs.mapValues { (voter, values) -> choices(state, voter)[values.first().toInt()] }
        val right = votes.filterValues { it.author == null }.keys
        val fooled = votes.values.mapNotNull { it.author }.groupingBy { it }.eachCount()
        val points = (right.associateWith { 2 }.entries + fooled.entries + mapOf(artist(state) to right.size).entries)
            .groupBy({ it.key }, { it.value })
            .mapValues { it.value.sum() }
        return state.copy(data = state.data.copy(votes = votes), step = "show ${state.step.substringAfter(' ')}")
            .plus(points)
            .becomes(penalties(votes.keys - right, 1))
    }

    override fun proceed(state: TableState<DoodleData>, context: ReduceContext): Transition<TableState<DoodleData>>? {
        val next = state.step.substringAfter(' ', "").toIntOrNull()?.plus(1) ?: return null
        return if (next < state.data.order.size) state.copy(step = "title $next").becomes() else null
    }

    override fun render(state: TableState<DoodleData>, viewer: PlayerId?): TableView = when {
        state.step == "draw" -> drawing(state, viewer)
        state.step == "nothing" -> table(state, title = text("Senki nem rajzolt.", "Nobody drew anything."))
        state.step.startsWith("show") -> shown(state)
        else -> guessing(state, viewer)
    }

    private fun drawing(state: TableState<DoodleData>, viewer: PlayerId?): TableView {
        val view = table(state, title = text("Rajzold le a titkos feladványt!", "Draw your secret prompt!"))
        return viewer?.let {
            view.copy(secret = listOf(state.data.prompts.getValue(it)), task = Task.Draw(state.sheets[it].orEmpty()))
        } ?: view
    }

    private fun guessing(state: TableState<DoodleData>, viewer: PlayerId?): TableView {
        val artist = artist(state)
        val drawing = Drawing(state.data.art.getValue(artist))
        if (state.step.startsWith("title")) {
            val view = table(state, title = text("Mi lehet ez? Adj neki címet!", "What is this? Give it a title!"))
            return view.copy(drawing = drawing, task = Task.Write(listOf(text("A címed", "Your title"))))
        }
        val view = table(state, title = text("Melyik az igazi cím?", "Which is the real title?"))
        val task = viewer?.takeIf { it != artist }?.let { voter -> Task.Pick(choices(state, voter).map { it.text }) }
        val board = state.data.titles.map { Line(it.text) }
        return view.copy(drawing = drawing, task = task, board = if (viewer == null) board else emptyList())
    }

    private fun shown(state: TableState<DoodleData>): TableView {
        val artist = artist(state)
        val board = state.data.titles.sortedBy { it.author != null }.map { title ->
            val voters = state.data.votes.filterValues { it == title }.keys
            val by = title.author?.let { state.name(it) } ?: state.name(artist)
            val notes =
                listOfNotNull(
                    same(by),
                    voters.takeIf {
                        it.isNotEmpty()
                    }?.let { likedBy(state.names(it)) },
                )
            Line(title.text, notes, strong = title.author == null)
        }
        return table(state, title = text("${state.name(artist)} rajza", "${state.name(artist)}'s drawing"))
            .copy(drawing = Drawing(state.data.art.getValue(artist), replay = true), board = board)
    }

    private companion object {
        const val LINES = 300
    }
}
