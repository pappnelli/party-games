package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Grade
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId
import hu.partygames.core.text.WordKey

data class JustOneData(
    val words: List<Card>,
    val clues: Map<PlayerId, String> = emptyMap(),
    val guess: String = "",
    val correct: Boolean = false,
)

/**
 * Cooperative: everyone writes a one-word clue, identical clues cancel out, then one player guesses.
 * Words are compared without accents and simple endings. Best played in one language.
 */
class JustOne(private val words: List<Card>) : TableGame<JustOneData>() {
    override val meta = meta("just-one", 3, 10)
    override fun swap(state: TableState<JustOneData>, context: ReduceContext): JustOneData? {
        val cards = state.data.words.swapped(state.round)?.takeIf { state.step == "clue" } ?: return null
        return state.data.copy(words = cards)
    }

    override val rules = schema(rounds(8, 13, default = 8), Grade.setting)

    override fun deal(context: SetupContext): Pair<JustOneData, Int> {
        val deck = words.dealt(context, context.rules.number(TableRules.ROUNDS))
        return JustOneData(deck) to minOf(context.rules.number(TableRules.ROUNDS), deck.size)
    }

    override fun open(state: TableState<JustOneData>, context: ReduceContext) =
        Opening(state.data.copy(clues = emptyMap(), guess = "", correct = false), "clue")

    override fun expected(state: TableState<JustOneData>): Set<PlayerId> = when (state.step) {
        "clue" -> state.ids.toSet() - state.turn.id
        "guess", "judge" -> setOf(state.turn.id)
        else -> emptySet()
    }

    private fun word(state: TableState<JustOneData>) = state.data.words.of(state.round).text

    private fun isWord(state: TableState<JustOneData>, typed: String): Boolean {
        val key = WordKey.of(typed)
        return key == WordKey.of(word(state).hu) || key == WordKey.of(word(state).en)
    }

    /** Clues nobody else wrote, and that are not the word itself. */
    private fun surviving(state: TableState<JustOneData>): List<String> {
        val groups = state.data.clues.values.groupBy { WordKey.of(it) }.values
        return groups.filter { it.size == 1 }.map { it.single() }.filterNot { isWord(state, it) }
    }

    override fun resolve(state: TableState<JustOneData>, context: ReduceContext): Transition<TableState<JustOneData>> {
        val said = state.inputs[state.turn.id]?.first()?.trim()
        return when {
            state.step == "clue" -> {
                val clues = state.inputs.mapValues { it.value.first().trim() }.filterValues { it.isNotEmpty() }
                state.copy(data = state.data.copy(clues = clues), step = "guess").becomes()
            }

            state.step == "guess" && said == SPOKEN -> state.copy(step = "judge").becomes()

            else -> scored(state)
        }
    }

    /** The guess, typed or judged by the table, turned into the round's result. */
    private fun scored(state: TableState<JustOneData>): Transition<TableState<JustOneData>> {
        val judged = state.step == "judge"
        val typed = state.inputs[state.turn.id]?.first()?.trim().orEmpty()
        // Of a spoken guess only its failure is worth keeping: a right one reads as any other.
        val guess = when {
            !judged -> typed
            typed == "1" -> SPOKEN
            else -> ""
        }
        val correct = if (judged) typed == "0" else guess.isNotEmpty() && isWord(state, guess)
        val passed = if (judged) typed.isEmpty() else guess.isEmpty()
        val score = (state.teamScore ?: 0) + if (correct) 1 else 0
        // A wrong guess costs the guesser a sip; passing is free.
        val penalty = if (!passed && !correct) penalties(listOf(state.turn.id), 1) else emptyList()
        return state.copy(
            data = state.data.copy(guess = guess, correct = correct),
            step = "result",
            teamScore = score,
        ).becomes(penalty)
    }

    override fun render(state: TableState<JustOneData>, viewer: PlayerId?): TableView {
        val guesser = state.turn
        val view = table(state)
        val word = word(state)
        return when (state.step) {
            "clue" -> view.copy(
                title = text("${guesser.name} találgat", "${guesser.name} guesses"),
                info = text("Írj egyetlen szót segítségnek!", "Write a one-word clue!"),
                secret = if (viewer == guesser.id) emptyList() else listOf(word),
                task = Task.Write(listOf(text("Segítő szó", "Clue")), maxLength = 24),
            )

            "guess" -> {
                val clues = surviving(state)
                val dropped = state.data.clues.size - clues.size
                view.copy(
                    title = text("${guesser.name}, mi a szó?", "${guesser.name}, what is the word?"),
                    info = text(
                        "Kiesett: $dropped. Üresen hagyva passzolsz.",
                        "Cancelled: $dropped. Empty means pass.",
                    ),
                    task = Task.Write(
                        listOf(text("A tipped", "Your guess")),
                        maxLength = 24,
                        optional = true,
                        spoken = true,
                    ),
                    board = clues.map { Line(same(it)) },
                )
            }

            "judge" -> view.copy(
                title = text("Kimondta: eltalálta?", "Said it: was it right?"),
                board = surviving(state).map { Line(same(it)) },
                choices = listOf(text("Eltalálta", "Right"), text("Nem találta el", "Wrong")),
            )

            else -> view.copy(
                title = word,
                info = when {
                    state.data.correct -> text("Eltalálta!", "Got it!")
                    state.data.guess == SPOKEN -> text("Nem találta el.", "Wrong.")
                    state.data.guess.isEmpty() -> text("Passz.", "Passed.")
                    else -> text("Nem: ${state.data.guess}", "No: ${state.data.guess}")
                },
                board = state.data.clues.map { (player, clue) ->
                    Line(same(clue), listOf(same(state.name(player))), strong = clue in surviving(state))
                },
            )
        }
    }
}
