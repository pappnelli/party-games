package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Grade
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId

private const val SUSPECTS = 2
private const val CAUGHT_WEIGHT = 3

object AlibiNetRules {
    const val QUESTIONS = "questions"
    const val TOLERANCE = "tolerance"
}

data class AlibiData(
    val case: Card?,
    val questions: List<Card>,
    val suspects: List<PlayerId> = emptyList(),
    val seconds: Int = 0,
    val tolerance: Int = 0,
    /** For each question what the two suspects typed. */
    val answers: List<List<String>> = emptyList(),
    val mismatches: Int = 0,
)

/** Two suspects answer the same questions on their own phones; the answers appear side by side. */
class AlibiNet(private val cards: List<Card>) : TableGame<AlibiData>() {
    override val meta = meta("alibi", 3, 12)
    override val rules = schema(
        RuleSetting.Choice(TableRules.SECONDS, listOf(60, 120, 180), 120),
        RuleSetting.Choice(AlibiNetRules.QUESTIONS, listOf(3, 5, 7), 5),
        RuleSetting.Choice(AlibiNetRules.TOLERANCE, listOf(0, 1, 2), 1),
        Grade.setting,
    )

    override fun deal(context: SetupContext): Pair<AlibiData, Int> {
        val count = context.rules.number(AlibiNetRules.QUESTIONS)
        val case = cards.filter { "case" in it.tags }.dealt(context, 1).firstOrNull()
        val questions = cards.filter { "question" in it.tags }.dealt(context, count).take(count)
        val data = AlibiData(
            case,
            questions,
            seconds = context.rules.number(TableRules.SECONDS),
            tolerance = context.rules.number(AlibiNetRules.TOLERANCE),
        )
        return data to if (case == null || questions.isEmpty()) 0 else 1
    }

    override fun open(state: TableState<AlibiData>, context: ReduceContext) =
        Opening(state.data.copy(suspects = state.ids.shuffled(context.random).take(SUSPECTS)), "prepare")

    private fun judges(state: TableState<AlibiData>) = state.ids - state.data.suspects.toSet()

    override fun expected(state: TableState<AlibiData>): Set<PlayerId> = when (state.step.substringBefore(' ')) {
        "answer" -> state.data.suspects.toSet()
        "judge" -> judges(state).toSet()
        else -> emptySet()
    }

    // The question's number is the number of questions already judged or being judged.
    private fun number(state: TableState<AlibiData>) = state.step.substringAfter(' ', "0").toInt()

    override fun proceed(state: TableState<AlibiData>, context: ReduceContext) =
        if (state.step == "prepare") state.copy(step = "answer 0").becomes() else null

    override fun accepts(state: TableState<AlibiData>, player: PlayerId, values: List<String>): Boolean =
        if (state.step.startsWith("answer")) values.firstOrNull()?.isNotBlank() == true else values.choice(2) != null

    override fun resolve(state: TableState<AlibiData>, context: ReduceContext): Transition<TableState<AlibiData>> {
        val number = number(state)
        if (state.step.startsWith("answer")) {
            val pair = state.data.suspects.map { state.inputs[it]?.first()?.trim() ?: "…" }
            val data = state.data.copy(answers = state.data.answers + listOf(pair))
            return state.copy(data = data, step = "judge $number").becomes()
        }
        val noes = state.inputs.values.count { it.first() == "1" }
        val differs = noes * 2 > state.inputs.size
        val data = state.data.copy(mismatches = state.data.mismatches + if (differs) 1 else 0)
        val next = state.copy(data = data)
        return if (number + 1 < data.questions.size) {
            next.copy(step = "answer ${number + 1}").becomes()
        } else {
            verdict(next)
        }
    }

    private fun verdict(state: TableState<AlibiData>): Transition<TableState<AlibiData>> {
        val caught = state.data.mismatches > state.data.tolerance
        val winners = if (caught) judges(state) else state.data.suspects
        val effects = if (caught) {
            penalties(state.data.suspects, CAUGHT_WEIGHT)
        } else {
            penalties(judges(state), 1)
        }
        return state.copy(step = "reveal").plus(winners.each(1)).becomes(effects)
    }

    override fun render(state: TableState<AlibiData>, viewer: PlayerId?): TableView {
        val data = state.data
        val names = state.names(data.suspects)
        val view = table(state, title = data.case?.text)
        val number = number(state)
        return when (state.step.substringBefore(' ')) {
            "prepare" -> view.copy(
                info = text("Gyanúsítottak: $names. Egyeztessetek!", "Suspects: $names. Get your story straight!"),
                secret = if (viewer in data.suspects) {
                    listOf(text("Menjetek félre, és egyeztessétek a sztorit!", "Step aside and agree on a story!"))
                } else {
                    emptyList()
                },
                seconds = data.seconds,
            )

            "answer" -> view.copy(
                title = data.questions[number].text,
                info = text("$names külön válaszol.", "$names answer separately."),
                task = Task.Write(listOf(text("A válaszod", "Your answer"))),
            )

            "judge" -> view.copy(
                title = data.questions[number].text,
                info = text("Egyezik?", "Do they match?"),
                board = data.suspects.mapIndexed { seat, suspect ->
                    Line(same("${state.name(suspect)}: ${data.answers[number][seat]}"), strong = true)
                },
                task = Task.Pick(listOf(text("Egyezik", "They match"), text("Nem egyezik", "They differ"))),
            )

            else -> view.copy(
                info = if (data.mismatches > data.tolerance) {
                    text(
                        "Lebuktatok: $names! Eltérés: ${data.mismatches}",
                        "Busted: $names! Mismatches: ${data.mismatches}",
                    )
                } else {
                    text(
                        "Megússzátok: $names. Eltérés: ${data.mismatches}",
                        "Free: $names. Mismatches: ${data.mismatches}",
                    )
                },
                board = data.answers.mapIndexed { index, pair ->
                    Line(data.questions[index].text, listOf(same(pair.joinToString("  |  "))))
                },
            )
        }
    }
}
