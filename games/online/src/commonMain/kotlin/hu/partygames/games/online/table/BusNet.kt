package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.model.PlayerId
import hu.partygames.games.cards.Bus
import hu.partygames.games.cards.BusAction
import hu.partygames.games.cards.BusGuess
import hu.partygames.games.cards.BusPhase
import hu.partygames.games.cards.BusState
import hu.partygames.games.cards.PlayingCard

data class BusNetData(val bus: BusState, val moves: Int = 0)

private val Questions = listOf(
    listOf(BusGuess.RED, BusGuess.BLACK),
    listOf(BusGuess.HIGHER, BusGuess.LOWER),
    listOf(BusGuess.INSIDE, BusGuess.OUTSIDE),
    listOf(BusGuess.SPADES, BusGuess.HEARTS, BusGuess.DIAMONDS, BusGuess.CLUBS),
)

private fun label(guess: BusGuess): LocalizedText = when (guess) {
    BusGuess.RED -> text("Piros", "Red")
    BusGuess.BLACK -> text("Fekete", "Black")
    BusGuess.HIGHER -> text("Magasabb", "Higher")
    BusGuess.LOWER -> text("Alacsonyabb", "Lower")
    BusGuess.INSIDE -> text("Közte", "Between")
    BusGuess.OUTSIDE -> text("Kívül", "Outside")
    BusGuess.SPADES -> text("Pikk", "Spades")
    BusGuess.HEARTS -> text("Kőr", "Hearts")
    BusGuess.DIAMONDS -> text("Káró", "Diamonds")
    BusGuess.CLUBS -> text("Treff", "Clubs")
}

/**
 * "Bus" over several phones: everyone guesses and hands out sips on their own phone, the table follows on
 * the big screen. Steps "guess:N", "give:N", "shown:N", "pyramid:N", "bus:N", "arrived:N".
 */
@Suppress("TooManyFunctions") // One function per hook of the template.
class BusNet : TableGame<BusNetData>() {
    private val bus = Bus()
    override val meta = bus.meta
    override val rules = bus.rules

    override fun deal(context: SetupContext) = BusNetData(bus.setup(context)) to 1

    override fun open(state: TableState<BusNetData>, context: ReduceContext) = Opening(state.data, "guess:0")

    private fun TableState<BusNetData>.kind() = step.substringBefore(':')

    private fun TableState<BusNetData>.to(kind: String, next: BusState) =
        copy(data = BusNetData(next, data.moves + 1), step = "$kind:${data.moves + 1}")

    private fun matching(state: TableState<BusNetData>) = state.data.bus.matching.keys.map { it.id }.toSet()

    override fun expected(state: TableState<BusNetData>): Set<PlayerId> {
        val game = state.data.bus
        return when (state.kind()) {
            "guess", "give" -> setOf(game.player.id)
            "pyramid" -> matching(state)
            "bus" -> setOfNotNull(game.rider?.id)
            else -> emptySet()
        }
    }

    /** Whom [player] may make drink. */
    private fun others(state: TableState<BusNetData>, player: PlayerId) = state.players.filter { it.id != player }

    private fun options(state: TableState<BusNetData>): List<BusGuess> =
        if (state.kind() == "bus") Questions[1] else Questions[state.data.bus.question]

    override fun accepts(state: TableState<BusNetData>, player: PlayerId, values: List<String>): Boolean =
        when (state.kind()) {
            "guess", "bus" -> values.choice(options(state).size) != null
            else -> values.choice(others(state, player).size) != null
        }

    override fun resolve(state: TableState<BusNetData>, context: ReduceContext): Transition<TableState<BusNetData>> =
        when (state.kind()) {
            "guess", "bus" -> guess(state, context)
            else -> give(state, context)
        }

    private fun guess(state: TableState<BusNetData>, context: ReduceContext): Transition<TableState<BusNetData>> {
        val riding = state.kind() == "bus"
        val options = options(state)
        // Whoever was not waited for gets a random guess.
        val reply = state.inputs.values.firstOrNull()?.first()?.toInt() ?: context.random.nextInt(options.size)
        val played = bus.reduce(state.data.bus, BusAction.Guess(options[reply]), context)
        val next = played.state
        val kind = when {
            riding && next.phase == BusPhase.ARRIVED -> "arrived"
            riding -> "bus"
            next.correct -> "give"
            else -> "shown"
        }
        return Transition(state.to(kind, next), played.effects)
    }

    /** The chosen ones are marked; the drinks follow when the host moves on. */
    private fun give(state: TableState<BusNetData>, context: ReduceContext): Transition<TableState<BusNetData>> {
        val chosen = state.inputs.map { (player, values) ->
            others(state, player)[values.first().toInt()].id
        }.distinct()
        val marked = chosen.fold(state.data.bus) { game, id -> bus.reduce(game, BusAction.Toggle(id), context).state }
        return state.to("shown", marked).becomes()
    }

    override fun proceed(state: TableState<BusNetData>, context: ReduceContext): Transition<TableState<BusNetData>> {
        val played = bus.reduce(state.data.bus, BusAction.Next, context)
        val next = played.state
        val kind = when (next.phase) {
            BusPhase.GUESS -> "guess"
            BusPhase.PYRAMID -> if (next.matching.isEmpty()) "shown" else "pyramid"
            BusPhase.BUS -> "bus"
            else -> "arrived"
        }
        return Transition(state.to(kind, next).copy(finished = next.finished), played.effects)
    }

    private fun hands(state: TableState<BusNetData>): LocalizedText {
        fun lines(word: (PlayingCard) -> String) = state.players.joinToString("\n") { player ->
            "${player.name}: ${state.data.bus.hands[player.id].orEmpty().joinToString(transform = word)}"
        }
        return text(lines { CardStyle.FRENCH.name(it).hu }, lines { CardStyle.FRENCH.name(it).en })
    }

    override fun render(state: TableState<BusNetData>, viewer: PlayerId?): TableView {
        val game = state.data.bus
        val card = game.card?.let(CardStyle.FRENCH::name) ?: same("")
        val view = table(state).copy(status = hands(state))
        val asked = viewer != null && viewer in expected(state)
        return when (game.phase) {
            BusPhase.GUESS -> view.copy(
                title = text("${game.player.name} tippel", "${game.player.name} guesses"),
                task = if (asked) Task.Pick(options(state).map(::label)) else null,
            )

            BusPhase.ANSWER -> view.copy(
                title = card,
                info = answered(state),
                task = if (asked) Task.Pick(others(state, viewer).map { same(it.name) }) else null,
            )

            BusPhase.PYRAMID -> view.copy(
                title = card,
                info = pyramid(state),
                task = if (asked) Task.Pick(others(state, viewer).map { same(it.name) }) else null,
            )

            else -> riding(state, view, asked, card)
        }
    }

    private fun answered(state: TableState<BusNetData>): LocalizedText {
        val game = state.data.bus
        val name = game.player.name
        val sips = game.question + 1
        val drinkers = state.names(game.selected)
        return when {
            !game.correct -> text("$name nem talált, iszik: $sips", "$name missed, drinks $sips")
            drinkers.isEmpty() -> text("$name talált, oszt: $sips", "$name is right and gives out $sips")
            else -> text("Iszik $sips kortyot: $drinkers", "Drinks $sips: $drinkers")
        }
    }

    private fun pyramid(state: TableState<BusNetData>): LocalizedText {
        val game = state.data.bus
        val givers = game.matching.keys.joinToString { it.name }.ifEmpty { "–" }
        val drinkers = state.names(game.selected).ifEmpty { "–" }
        val head = "${game.step}/${game.pyramid.size} · ${game.rowValue}×"
        return text(
            "Piramis $head\nOszthat: $givers\nIszik: $drinkers",
            "Pyramid $head\nMay give: $givers\nDrinks: $drinkers",
        )
    }

    private fun riding(state: TableState<BusNetData>, view: TableView, asked: Boolean, card: LocalizedText): TableView {
        val game = state.data.bus
        val rider = game.rider?.name.orEmpty()
        val progress = "${game.streak}/${game.busLength}"
        return view.copy(
            title = card,
            info = if (game.phase == BusPhase.ARRIVED) {
                text("$rider leszállt a buszról!", "$rider got off the bus!")
            } else {
                text("$rider buszozik: $progress", "$rider rides the bus: $progress")
            },
            task = if (asked) Task.Pick(options(state).map(::label)) else null,
        )
    }
}
