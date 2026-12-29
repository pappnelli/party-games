package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Heat
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId

private const val STATEMENTS = 3

/** The lie is typed into the last field. */
private const val LIE_FIELD = STATEMENTS - 1

/** What one author wrote, in the order it is shown. */
data class Written(val author: PlayerId, val texts: List<String>, val lie: Int = -1)

data class GuessData(
    val deck: List<Card>,
    val written: List<Written> = emptyList(),
    val guesses: Map<PlayerId, Int> = emptyMap(),
    /** The profile cards, for players short of ideas. */
    val facts: Map<PlayerId, Map<String, String>> = emptyMap(),
)

/**
 * Everyone writes something about themselves, then the texts come up one by one for the others to guess:
 * steps "write", then "guess N" and "show N" for each author.
 */
@Suppress("TooManyFunctions") // One function per hook of the template.
abstract class GuessWritten(private val cards: List<Card>) : TableGame<GuessData>() {
    override fun swap(state: TableState<GuessData>, context: ReduceContext): GuessData? {
        val cards = state.data.deck.swapped(state.round)?.takeIf { state.step == "write" } ?: return null
        return state.data.copy(deck = cards)
    }

    override val rules = schema(rounds(1, 2, 3, default = 1), Heat.setting)

    protected abstract val fields: Task.Write
    protected abstract val ask: LocalizedText

    protected abstract fun written(author: PlayerId, values: List<String>, context: ReduceContext): Written

    /** The choices a guesser has, and which of them is right. */
    protected abstract fun options(state: TableState<GuessData>, guesser: PlayerId): List<String>

    protected abstract fun answer(state: TableState<GuessData>, guesser: PlayerId): Int

    protected abstract fun shown(state: TableState<GuessData>, view: TableView): TableView

    override fun deal(context: SetupContext): Pair<GuessData, Int> {
        val deck = cards.dealt(context, context.rules.number(TableRules.ROUNDS))
        return GuessData(deck, facts = context.answers()) to
            if (deck.isEmpty()) 0 else context.rules.number(TableRules.ROUNDS)
    }

    override fun open(state: TableState<GuessData>, context: ReduceContext) =
        Opening(state.data.copy(written = emptyList(), guesses = emptyMap()), "write")

    private fun index(state: TableState<GuessData>) = state.step.substringAfter(' ', "").toIntOrNull() ?: 0

    protected fun current(state: TableState<GuessData>): Written = state.data.written[index(state)]

    override fun expected(state: TableState<GuessData>): Set<PlayerId> = when {
        state.step == "write" -> state.ids.toSet()
        state.step.startsWith("guess") -> state.ids.toSet() - current(state).author
        else -> emptySet()
    }

    override fun accepts(state: TableState<GuessData>, player: PlayerId, values: List<String>): Boolean =
        if (state.step == "write") {
            values.size == fields.fields.size && values.all { it.isNotBlank() }
        } else {
            values.choice(options(state, player).size) != null
        }

    override fun resolve(state: TableState<GuessData>, context: ReduceContext): Transition<TableState<GuessData>> {
        if (state.step == "write") {
            val all = state.inputs.map { (author, values) -> written(author, values.map { it.trim() }, context) }
            val data = state.data.copy(written = all.shuffled(context.random))
            val next = state.copy(data = data, step = "guess 0")
            return if (all.isEmpty()) state.copy(finished = true).becomes() else next.becomes()
        }
        val guesses = state.inputs.mapValues { it.value.first().toInt() }
        val right = guesses.filter { (guesser, guess) -> guess == answer(state, guesser) }.keys
        val wrong = guesses.keys - right
        // Fooling people pays too.
        val points = right.each(1) + (current(state).author to wrong.size)
        return state.copy(data = state.data.copy(guesses = guesses), step = "show ${index(state)}")
            .plus(points)
            .becomes(penalties(wrong, 1))
    }

    override fun proceed(state: TableState<GuessData>, context: ReduceContext): Transition<TableState<GuessData>>? {
        val next = index(state) + 1
        return if (next < state.data.written.size) state.copy(step = "guess $next").becomes() else null
    }

    /** What a player is shown while writing. */
    protected open fun ideas(state: TableState<GuessData>, viewer: PlayerId?): List<LocalizedText> = emptyList()

    override fun render(state: TableState<GuessData>, viewer: PlayerId?): TableView = when {
        state.step == "write" -> table(state, title = ask).copy(task = fields, secret = ideas(state, viewer))
        state.step.startsWith("guess") -> guessing(state, viewer)
        else -> shown(state, table(state))
    }

    private fun guessing(state: TableState<GuessData>, viewer: PlayerId?): TableView {
        val view = table(state)
        val task = viewer?.takeIf { it != current(state).author }
            ?.let { guesser -> Task.Pick(options(state, guesser).map { same(it) }) }
        return question(state, view).copy(task = task)
    }

    protected abstract fun question(state: TableState<GuessData>, view: TableView): TableView
}

class TwoTruthsNet(private val topics: List<Card>) : GuessWritten(topics) {
    override val meta = meta("two-truths", 3, 12)
    override val fields = Task.Write(
        listOf(text("Igaz állítás", "True statement"), text("Igaz állítás", "True statement"), text("Kamu", "Lie")),
    )
    override val ask = text("Két igaz, egy kamu magadról", "Two truths and a lie about you")

    override fun written(author: PlayerId, values: List<String>, context: ReduceContext): Written {
        val order = values.indices.shuffled(context.random)
        return Written(author, order.map { values[it] }, order.indexOf(LIE_FIELD))
    }

    override fun ideas(state: TableState<GuessData>, viewer: PlayerId?): List<LocalizedText> {
        val known = state.data.facts[viewer].orEmpty()
        return ProfileQuestions.mapNotNull { question ->
            known[question.key]?.let { answer ->
                text(
                    "Ötlet a profilodból. ${question.ask.hu} $answer",
                    "From your profile. ${question.ask.en} $answer",
                )
            }
        }
    }

    override fun options(state: TableState<GuessData>, guesser: PlayerId) = current(state).texts

    override fun answer(state: TableState<GuessData>, guesser: PlayerId) = current(state).lie

    override fun question(state: TableState<GuessData>, view: TableView): TableView {
        val name = state.name(current(state).author)
        return view.copy(
            title = text("$name: melyik a kamu?", "$name: which one is the lie?"),
            board = current(state).texts.map { Line(same(it)) },
        )
    }

    override fun shown(state: TableState<GuessData>, view: TableView): TableView {
        val written = current(state)
        return view.copy(
            title = same(state.name(written.author)),
            board = written.texts.mapIndexed { index, statement ->
                val who = state.data.guesses.filterValues { it == index }.keys
                val notes = if (who.isEmpty()) emptyList() else listOf(same(state.names(who)))
                Line(same(statement), notes, strong = index == written.lie)
            },
        )
    }
}

class WhoSaidNet(cards: List<Card>) : GuessWritten(cards) {
    override val meta = meta("who-said-it", 3, 16)
    override val fields = Task.Write(listOf(text("A mondatod", "Your line")))
    override val ask = text("Írj valamit, amit csak te mondanál!", "Write something only you would say!")
    private val prompts = cards

    override fun written(author: PlayerId, values: List<String>, context: ReduceContext) = Written(author, values)

    private fun suspects(state: TableState<GuessData>, guesser: PlayerId) = state.ids - guesser

    override fun options(state: TableState<GuessData>, guesser: PlayerId) =
        suspects(state, guesser).map { state.name(it) }

    override fun answer(state: TableState<GuessData>, guesser: PlayerId) =
        suspects(state, guesser).indexOf(current(state).author)

    override fun render(state: TableState<GuessData>, viewer: PlayerId?): TableView {
        val view = super.render(state, viewer)
        // The prompt card changes every round and says what to write about.
        return if (state.step == "write" && state.data.deck.isNotEmpty()) {
            view.copy(info = state.data.deck.of(state.round).text)
        } else {
            view
        }
    }

    override fun question(state: TableState<GuessData>, view: TableView) = view.copy(
        title = same("„${current(state).texts.first()}”"),
        info = text("Ki mondta?", "Who said it?"),
    )

    override fun shown(state: TableState<GuessData>, view: TableView): TableView {
        val written = current(state)
        val right = state.data.guesses.filter { (guesser, guess) -> guess == answer(state, guesser) }.keys
        return view.copy(
            title = same("„${written.texts.first()}”"),
            board = listOf(
                Line(same(state.name(written.author)), strong = true),
                Line(text("Eltalálta: ${state.names(right)}", "Guessed right: ${state.names(right)}")),
            ),
        )
    }
}
