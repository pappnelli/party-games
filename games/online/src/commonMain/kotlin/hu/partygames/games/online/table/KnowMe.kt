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

private const val FACT_OPTIONS = 4

/** A question about one player; [truth] is set when the profile card already tells the answer. */
data class Question(val about: PlayerId?, val ask: LocalizedText, val options: List<LocalizedText>, val truth: Int?)

data class KnowData(
    val cards: List<Card>,
    val facts: Map<PlayerId, Map<String, String>>,
    val question: Question? = null,
    val replies: Map<PlayerId, Int> = emptyMap(),
    val truth: Int? = null,
)

/** "What would Anna answer?" Everyone guesses while Anna answers in secret. */
class KnowMe(private val cards: List<Card>) : TableGame<KnowData>() {
    override val meta = meta("know-me", 2)
    override fun swap(state: TableState<KnowData>, context: ReduceContext): KnowData? {
        val cards = state.data.cards.swapped(state.round)?.takeIf { state.step == "answer" } ?: return null
        return reopened(state, state.data.copy(cards = cards), context)
    }

    override val rules = schema(rounds(5, 8, 12, default = 8), Heat.setting)

    override fun deal(context: SetupContext): Pair<KnowData, Int> {
        val deck = cards.dealt(context, context.rules.number(TableRules.ROUNDS))
        return KnowData(deck, context.answers()) to
            if (deck.isEmpty()) 0 else context.rules.number(TableRules.ROUNDS)
    }

    /** Every other round asks about the profile card, if there are enough different answers to choose from. */
    private fun fromProfile(state: TableState<KnowData>, context: ReduceContext): Question? {
        val subject = state.turn
        val known = state.data.facts[subject.id].orEmpty()
        val usable = ProfileQuestions.filter { question ->
            question.key in known && state.data.facts.values.mapNotNull { it[question.key] }.distinct().size > 2
        }
        if (state.round % 2 != 0 || usable.isEmpty()) return null
        val question = usable.random(context.random)
        val right = known.getValue(question.key)
        val others = state.data.facts.values.mapNotNull { it[question.key] }.distinct() - right
        val options = (others.shuffled(context.random).take(FACT_OPTIONS - 1) + right).shuffled(context.random)
        return Question(
            subject.id,
            question.about.fill("name", subject.name),
            options.map {
                same(it)
            },
            options.indexOf(right),
        )
    }

    override fun open(state: TableState<KnowData>, context: ReduceContext): Opening<KnowData> {
        val question = fromProfile(state, context) ?: state.data.cards.of(state.round).parts().let { parts ->
            val name = state.turn.name
            Question(state.turn.id, text("$name: ${parts[0].hu}", "$name: ${parts[0].en}"), parts.drop(1), null)
        }
        return Opening(state.data.copy(question = question, replies = emptyMap(), truth = null), "answer")
    }

    override fun expected(state: TableState<KnowData>): Set<PlayerId> {
        val question = state.data.question
        return when {
            state.step != "answer" || question == null -> emptySet()

            // The answer is already on the profile card, so its owner stays quiet.
            question.truth != null -> state.ids.toSet() - state.turn.id

            else -> state.ids.toSet()
        }
    }

    override fun accepts(state: TableState<KnowData>, player: PlayerId, values: List<String>): Boolean =
        values.choice(state.data.question?.options?.size ?: 0) != null

    override fun resolve(state: TableState<KnowData>, context: ReduceContext): Transition<TableState<KnowData>> {
        val replies = state.inputs.mapValues { it.value.first().toInt() }
        val truth = state.data.question?.truth ?: replies[state.turn.id]
        val guesses = replies - state.turn.id
        val right = guesses.filterValues { it == truth }.keys
        val wrong = if (truth == null) emptySet() else guesses.keys - right
        val points = right.each(1) + (state.turn.id to right.size)
        return state.copy(data = state.data.copy(replies = replies, truth = truth), step = "reveal")
            .plus(points)
            .becomes(penalties(wrong, 1))
    }

    override fun render(state: TableState<KnowData>, viewer: PlayerId?): TableView {
        val question = state.data.question!!
        val subject = state.turn.name
        val view = table(state, title = question.ask)
        return when (state.step) {
            "answer" -> view.copy(
                info = if (viewer == state.turn.id) {
                    text("Válaszolj őszintén!", "Answer honestly!")
                } else {
                    text("Mit válaszol $subject?", "What will $subject say?")
                },
                task = Task.Pick(question.options),
                board = question.options.map { Line(it) },
            )

            else -> view.copy(
                board = question.options.mapIndexed { index, option ->
                    val who = state.data.replies.filterValues { it == index }.keys - state.turn.id
                    Line(
                        option,
                        if (who.isEmpty()) emptyList() else listOf(same(state.names(who))),
                        strong = index == state.data.truth,
                    )
                },
            )
        }
    }
}
