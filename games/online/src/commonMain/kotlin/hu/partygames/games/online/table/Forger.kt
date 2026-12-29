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
import hu.partygames.core.text.WordKey

private const val LAPS = "laps"

data class ForgerData(
    val deck: List<Card>,
    val fake: PlayerId? = null,
    val lines: List<Ink> = emptyList(),
    val fakeWon: Boolean = false,
    val laps: Int = 2,
)

/**
 * The fake artist over several phones: everyone adds one line to a shared picture, one of them without
 * knowing what it is. Steps "draw N", then "vote", "guess" if the fake is caught, and "show".
 */
@Suppress("TooManyFunctions") // One function per hook of the template.
class FakeArtistNet(private val cards: List<Card>) : TableGame<ForgerData>() {
    override val meta = meta("fake-artist", 4, 10)
    override fun swap(state: TableState<ForgerData>, context: ReduceContext): ForgerData? {
        val cards = state.data.deck.swapped(state.round)?.takeIf { state.step == "draw 0" } ?: return null
        return state.data.copy(deck = cards)
    }

    override val rules =
        schema(rounds(1, 2, 3, default = 1), RuleSetting.Choice(LAPS, listOf(1, 2, 3), default = 2), Grade.setting)

    override fun deal(context: SetupContext): Pair<ForgerData, Int> {
        val deck = cards.dealt(context, context.rules.number(TableRules.ROUNDS))
        val rounds = if (deck.isEmpty()) 0 else context.rules.number(TableRules.ROUNDS)
        return ForgerData(deck, laps = context.rules.number(LAPS)) to rounds
    }

    override fun open(state: TableState<ForgerData>, context: ReduceContext) =
        Opening(ForgerData(state.data.deck, state.ids.random(context.random), laps = state.data.laps), "draw 0")

    private fun turnOf(state: TableState<ForgerData>) = state.step.substringAfter(' ').toInt() % state.players.size

    override fun expected(state: TableState<ForgerData>): Set<PlayerId> = when {
        state.step.startsWith("draw") -> setOf(state.ids[turnOf(state)])
        state.step == "vote" -> state.ids.toSet()
        state.step == "guess" -> setOfNotNull(state.data.fake)
        else -> emptySet()
    }

    override fun pen(state: TableState<ForgerData>, player: PlayerId) =
        if (state.step.startsWith("draw")) Pen(1, ink = turnOf(state) % INK_COUNT, live = true) else null

    private fun suspects(state: TableState<ForgerData>, voter: PlayerId) = state.ids - voter

    override fun accepts(state: TableState<ForgerData>, player: PlayerId, values: List<String>): Boolean = when {
        state.step.startsWith("draw") -> values == listOf(DONE)
        state.step == "vote" -> values.choice(suspects(state, player).size) != null
        else -> values.firstOrNull()?.isNotBlank() == true
    }

    private fun card(state: TableState<ForgerData>) = state.data.deck.of(state.round).text

    /** A card reads "Animals: giraffe". */
    private fun part(text: LocalizedText, word: Boolean) = LocalizedText(
        if (word) text.hu.substringAfter(':').trim() else text.hu.substringBefore(':'),
        if (word) text.en.substringAfter(':').trim() else text.en.substringBefore(':'),
    )

    override fun resolve(state: TableState<ForgerData>, context: ReduceContext) = when {
        state.step.startsWith("draw") -> nextLine(state)
        state.step == "vote" -> accuse(state)
        else -> guess(state)
    }

    private fun nextLine(state: TableState<ForgerData>): Transition<TableState<ForgerData>> {
        val drawn = state.sheets.values.flatten()
        val next = state.step.substringAfter(' ').toInt() + 1
        val step = if (next < state.players.size * state.data.laps) "draw $next" else "vote"
        return state.copy(data = state.data.copy(lines = state.data.lines + drawn), step = step).becomes()
    }

    /** A tie lets the fake slip away. */
    private fun accuse(state: TableState<ForgerData>): Transition<TableState<ForgerData>> {
        val votes = state.inputs
            .map { (voter, values) -> suspects(state, voter)[values.first().toInt()] }
            .groupingBy { it }
            .eachCount()
        val accused = votes.filterValues { it == votes.values.maxOrNull() }.keys.singleOrNull()
        return if (accused == state.data.fake) state.copy(step = "guess").becomes() else finish(state, fakeWins = true)
    }

    private fun guess(state: TableState<ForgerData>): Transition<TableState<ForgerData>> {
        val key = WordKey.of(state.inputs.values.firstOrNull()?.first().orEmpty())
        val word = part(card(state), word = true)
        return finish(state, fakeWins = key == WordKey.of(word.hu) || key == WordKey.of(word.en))
    }

    private fun finish(state: TableState<ForgerData>, fakeWins: Boolean): Transition<TableState<ForgerData>> {
        val fake = requireNotNull(state.data.fake)
        val others = state.ids - fake
        val points = if (fakeWins) mapOf(fake to 2) else others.associateWith { 1 }
        val effects = if (fakeWins) penalties(others, 1) else penalties(listOf(fake), 3)
        return state.copy(data = state.data.copy(fakeWon = fakeWins), step = "show").plus(points).becomes(effects)
    }

    override fun render(state: TableState<ForgerData>, viewer: PlayerId?): TableView {
        if (state.step == "show") return shown(state)
        val secret = viewer?.let {
            listOf(
                if (it == state.data.fake) {
                    text("Te vagy a hamis művész!", "You are the fake artist!")
                } else {
                    part(card(state), word = true)
                },
            )
        }.orEmpty()
        val view = table(state, title = part(card(state), word = false))
            .copy(secret = secret, drawing = Drawing(state.data.lines + state.sheets.values.flatten()))
        return when {
            state.step.startsWith("draw") -> drawing(state, viewer, view)
            state.step == "vote" -> voting(state, viewer, view)
            else -> caught(state, viewer, view)
        }
    }

    private fun drawing(state: TableState<ForgerData>, viewer: PlayerId?, view: TableView): TableView {
        val artist = state.ids[turnOf(state)]
        val name = state.name(artist)
        val info = text("$name húz egy vonalat", "$name draws one line")
        if (viewer != artist || artist in state.inputs) return view.copy(info = info)
        // The one drawing works on the sheet itself, the others watch it.
        val sheet = state.data.lines + state.sheets[artist].orEmpty()
        val task = Task.Draw(sheet, state.data.lines.size + 1, turnOf(state) % INK_COUNT, live = true)
        return view.copy(info = info, drawing = null, task = task)
    }

    private fun voting(state: TableState<ForgerData>, viewer: PlayerId?, view: TableView): TableView {
        val task = viewer?.let { voter -> Task.Pick(suspects(state, voter).map { same(state.name(it)) }) }
        return view.copy(info = text("Ki a hamis művész?", "Who is the fake?"), task = task)
    }

    private fun caught(state: TableState<ForgerData>, viewer: PlayerId?, view: TableView): TableView {
        val name = state.name(requireNotNull(state.data.fake))
        val info = text("Lebukott: $name! Utolsó esélye kitalálni.", "Caught: $name! One last guess.")
        val task = Task.Write(listOf(text("Mit rajzoltunk?", "What did we draw?")))
        return view.copy(info = info, task = task.takeIf { viewer == state.data.fake })
    }

    private fun shown(state: TableState<ForgerData>): TableView {
        val name = "${state.name(requireNotNull(state.data.fake))}"
        val outcome = if (state.data.fakeWon) {
            text("A hamis művész nyert!", "The fake artist wins!")
        } else {
            text("A többiek nyertek!", "The others win!")
        }
        return table(state, title = card(state), info = outcome).copy(
            drawing = Drawing(state.data.lines, replay = true),
            board = listOf(Line(same(name), strong = true)),
        )
    }
}
