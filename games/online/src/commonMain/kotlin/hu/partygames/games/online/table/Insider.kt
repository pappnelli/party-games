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

private const val WON_POINTS = 2

data class InsiderData(
    val deck: List<Card>,
    val seconds: Int,
    val master: PlayerId? = null,
    val insider: PlayerId? = null,
    val guessed: Boolean = false,
    val accused: Set<PlayerId> = emptySet(),
)

/** Guess the word with yes/no questions while one of you, who knows it, secretly steers. */
class InsiderNet(private val words: List<Card>) : TableGame<InsiderData>() {
    override val meta = meta("insider", 4, 12)
    override fun swap(state: TableState<InsiderData>, context: ReduceContext): InsiderData? {
        val cards = state.data.deck.swapped(state.round)?.takeIf { state.step == "read" } ?: return null
        return state.data.copy(deck = cards)
    }
    override val rules = schema(
        rounds(3, 5, 8, default = 3),
        RuleSetting.Choice(TableRules.SECONDS, listOf(180, 300, 480), 300),
        Grade.setting,
    )

    override fun deal(context: SetupContext): Pair<InsiderData, Int> {
        val deck = words.dealt(context, context.rules.number(TableRules.ROUNDS))
        return InsiderData(deck, context.rules.number(TableRules.SECONDS)) to
            minOf(context.rules.number(TableRules.ROUNDS), deck.size)
    }

    override fun open(state: TableState<InsiderData>, context: ReduceContext): Opening<InsiderData> {
        val (master, insider) = state.ids.shuffled(context.random)
        return Opening(
            state.data.copy(master = master, insider = insider, guessed = false, accused = emptySet()),
            "read",
        )
    }

    private fun voters(state: TableState<InsiderData>) = state.ids.filter { it != state.data.master }

    override fun expected(state: TableState<InsiderData>): Set<PlayerId> = when (state.step) {
        "read" -> state.ids.toSet()
        "talk" -> setOfNotNull(state.data.master)
        "vote" -> voters(state).toSet()
        else -> emptySet()
    }

    private fun suspects(state: TableState<InsiderData>, voter: PlayerId) = voters(state) - voter

    override fun accepts(state: TableState<InsiderData>, player: PlayerId, values: List<String>): Boolean {
        val size = when (state.step) {
            "talk" -> 2
            "vote" -> suspects(state, player).size
            else -> 1
        }
        return values.choice(size) != null
    }

    override fun resolve(state: TableState<InsiderData>, context: ReduceContext): Transition<TableState<InsiderData>> =
        when (state.step) {
            "read" -> state.copy(step = "talk").becomes()

            "talk" -> {
                val guessed = state.inputs[state.data.master]?.first() == "0"
                val next = state.copy(
                    data = state.data.copy(guessed = guessed),
                    step = if (guessed) "vote" else "reveal",
                )
                // Nobody found the word: everybody loses.
                next.becomes(if (guessed) emptyList() else penalties(state.ids, 1))
            }

            else -> {
                val accused = state.inputs.map { (voter, values) -> suspects(state, voter)[values.first().toInt()] }
                    .mostChosen()
                val insider = state.data.insider!!
                val caught = accused == setOf(insider)
                val winners = if (caught) state.ids - insider else listOf(insider)
                state.copy(data = state.data.copy(accused = accused), step = "reveal")
                    .plus(winners.each(if (caught) 1 else WON_POINTS))
                    .becomes(penalties(state.ids - winners.toSet(), 1))
            }
        }

    override fun render(state: TableState<InsiderData>, viewer: PlayerId?): TableView {
        val data = state.data
        val master = state.name(data.master!!)
        val word = data.deck.of(state.round).text
        val secret = when (viewer) {
            null -> emptyList()

            data.master -> listOf(text("Te vagy a mester. Szó: ${word.hu}", "You are the master. Word: ${word.en}"))

            data.insider -> listOf(
                text("Te vagy a beépített! Szó: ${word.hu}", "You are the insider! Word: ${word.en}"),
            )

            else -> listOf(text("Közember vagy, nem tudod a szót.", "You are a commoner; you do not know the word."))
        }
        val view = table(state).copy(secret = secret)
        return when (state.step) {
            "read" -> view.copy(title = text("A mester: $master", "The master: $master"), task = Ready)

            "talk" -> view.copy(
                title = text("Kérdezzétek a mestert: $master!", "Question $master!"),
                info = text("Csak igen/nem kérdés.", "Yes or no questions only."),
                task = Task.Pick(listOf(text("Kitalálták", "They got it"), text("Nem sikerült", "They failed"))),
                seconds = data.seconds,
            )

            "vote" -> view.copy(
                title = text("Ki volt a beépített?", "Who was the insider?"),
                task = viewer?.takeIf { it != data.master }
                    ?.let { voter -> Task.Pick(suspects(state, voter).map { same(state.name(it)) }) },
            )

            else -> view.copy(
                title = word,
                board = listOf(
                    Line(
                        text("A beépített: ${state.name(data.insider!!)}", "The insider: ${state.name(data.insider)}"),
                        strong = true,
                    ),
                ),
            )
        }
    }
}
