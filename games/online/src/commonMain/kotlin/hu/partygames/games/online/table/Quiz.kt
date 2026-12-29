package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Grade
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId

private const val ANSWER_SECONDS = 20
private const val BASE_POINTS = 100
private const val SPEED_POINTS = 100
private const val MILLIS = 1000

object QuizRules {
    /** The players write the questions themselves. */
    const val OWN = "own"
}

/** The first of the [options] is the right one. */
data class QuizQuestion(val ask: LocalizedText, val options: List<LocalizedText>, val author: PlayerId? = null)

data class QuizData(
    val questions: List<QuizQuestion>,
    val own: Boolean,
    /** The order the options are shown in. */
    val order: List<Int> = emptyList(),
    val openedAt: Long = 0,
    val replies: Map<PlayerId, Int> = emptyMap(),
    val gained: Map<PlayerId, Int> = emptyMap(),
)

/** Four answers, one is right, and the faster you are the more it is worth. */
class Quiz(private val cards: List<Card>) : TableGame<QuizData>() {
    override val meta = meta("quiz", 2)
    override fun swap(state: TableState<QuizData>, context: ReduceContext): QuizData? {
        val cards = state.data.questions.swapped(state.round)?.takeIf { state.step == "ask" } ?: return null
        return state.data.copy(questions = cards)
    }

    override val rules = schema(
        rounds(5, 8, 12, default = 8),
        RuleSetting.Toggle(QuizRules.OWN, false),
        Grade.setting,
    )

    override fun deal(context: SetupContext): Pair<QuizData, Int> {
        val own = context.rules.flag(QuizRules.OWN)
        val questions = cards.dealt(context, context.rules.number(TableRules.ROUNDS)).map { card ->
            val parts = card.parts()
            QuizQuestion(parts.first(), parts.drop(1))
        }
        val count = if (own) context.players.size else minOf(context.rules.number(TableRules.ROUNDS), questions.size)
        return QuizData(questions, own) to count
    }

    private fun ask(data: QuizData, round: Int, context: ReduceContext): QuizData {
        val question = data.questions[(round - 1) % data.questions.size]
        return data.copy(
            order = question.options.indices.shuffled(context.random),
            openedAt = context.now,
            replies = emptyMap(),
            gained = emptyMap(),
        )
    }

    override fun open(state: TableState<QuizData>, context: ReduceContext): Opening<QuizData> =
        if (state.data.own && state.round == 1) {
            Opening(state.data.copy(questions = emptyList()), "write")
        } else {
            Opening(ask(state.data, state.round, context), "ask")
        }

    private fun question(state: TableState<QuizData>) =
        state.data.questions[(state.round - 1) % state.data.questions.size]

    override fun expected(state: TableState<QuizData>): Set<PlayerId> = when (state.step) {
        "write" -> state.ids.toSet()
        "ask" -> state.ids.toSet() - setOfNotNull(question(state).author)
        else -> emptySet()
    }

    override fun accepts(state: TableState<QuizData>, player: PlayerId, values: List<String>): Boolean =
        if (state.step == "write") {
            values.size == OPTIONS + 1 && values.all { it.isNotBlank() }
        } else {
            values.choice(state.data.order.size) != null
        }

    override fun resolve(state: TableState<QuizData>, context: ReduceContext): Transition<TableState<QuizData>> =
        if (state.step == "write") written(state, context) else scored(state)

    private fun written(state: TableState<QuizData>, context: ReduceContext): Transition<TableState<QuizData>> {
        val questions = state.inputs.map { (author, values) ->
            QuizQuestion(same(values.first().trim()), values.drop(1).map { same(it.trim()) }, author)
        }.shuffled(context.random)
        // Nobody wrote a question: there is nothing to ask.
        if (questions.isEmpty()) return state.copy(finished = true).becomes()
        val data = ask(state.data.copy(questions = questions), state.round, context)
        return state.copy(data = data, step = "ask", totalRounds = questions.size).becomes()
    }

    private fun scored(state: TableState<QuizData>): Transition<TableState<QuizData>> {
        val data = state.data
        val replies = state.inputs.mapValues { data.order[it.value.first().toInt()] }
        val gained = replies.filterValues { it == 0 }.mapValues { (player, _) ->
            val taken = (state.times.getValue(player) - data.openedAt).coerceIn(0, (ANSWER_SECONDS * MILLIS).toLong())
            BASE_POINTS + (SPEED_POINTS - taken * SPEED_POINTS / (ANSWER_SECONDS * MILLIS)).toInt()
        }
        return state.copy(data = data.copy(replies = replies, gained = gained), step = "reveal")
            .plus(gained)
            .becomes(penalties(replies.filterValues { it != 0 }.keys, 1))
    }

    override fun render(state: TableState<QuizData>, viewer: PlayerId?): TableView {
        if (state.step == "write") {
            return table(state, title = text("Írj egy kérdést!", "Write a question!")).copy(
                task = Task.Write(
                    listOf(
                        text("Kérdés", "Question"),
                        text("A helyes válasz", "The right answer"),
                        text("Rossz válasz", "Wrong answer"),
                        text("Rossz válasz", "Wrong answer"),
                        text("Rossz válasz", "Wrong answer"),
                    ),
                ),
            )
        }
        val question = question(state)
        val view = table(state, title = question.ask)
        return if (state.step == "ask") {
            view.copy(
                info = question.author?.let { text("${state.name(it)} kérdése", "${state.name(it)}'s question") },
                task = Task.Pick(state.data.order.map { question.options[it] }),
                seconds = ANSWER_SECONDS,
                board = state.data.order.map { Line(question.options[it]) },
            )
        } else {
            view.copy(
                board = question.options.mapIndexed { index, option ->
                    val who = state.data.replies.filterValues { it == index }.keys
                    val names = who.joinToString { player ->
                        state.name(player) + (state.data.gained[player]?.let { " +$it" }.orEmpty())
                    }
                    Line(option, if (who.isEmpty()) emptyList() else listOf(same(names)), strong = index == 0)
                },
            )
        }
    }

    private companion object {
        const val OPTIONS = 4
    }
}
