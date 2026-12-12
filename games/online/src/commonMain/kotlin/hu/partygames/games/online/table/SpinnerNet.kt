package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.model.Language
import hu.partygames.core.model.PlayerId
import hu.partygames.core.text.NameTemplate
import hu.partygames.games.deck.Spinner
import hu.partygames.games.deck.SpinnerAction
import hu.partygames.games.deck.SpinnerState

data class SpinnerNetData(val spin: SpinnerState, val moves: Int = 0)

/**
 * The one-phone "Spinner" on the big screen: its rules stay as they are, the phones tap who has to drink
 * and the host moves on. Steps "card:N".
 */
class SpinnerNet(cards: List<Card>) : TableGame<SpinnerNetData>() {
    private val spinner = Spinner(cards)
    override val meta = spinner.meta
    override val rules = spinner.rules

    override fun deal(context: SetupContext) = SpinnerNetData(spinner.setup(context)).let { data ->
        data to if (data.spin.finished) 0 else 1
    }

    override fun open(state: TableState<SpinnerNetData>, context: ReduceContext) = Opening(state.data, "card:0")

    override fun expected(state: TableState<SpinnerNetData>): Set<PlayerId> = emptySet()

    override fun resolve(state: TableState<SpinnerNetData>, context: ReduceContext) = Transition(state)

    /** A tap on a name marks or unmarks a drinker. */
    override fun receive(
        state: TableState<SpinnerNetData>,
        send: TableAction.Send,
        context: ReduceContext,
    ): Transition<TableState<SpinnerNetData>> {
        val index = send.values.choice(state.players.size) ?: return Transition(state)
        val toggled = spinner.reduce(state.data.spin, SpinnerAction.Toggle(state.ids[index]), context).state
        return Transition(state.copy(data = state.data.copy(spin = toggled)))
    }

    override fun proceed(
        state: TableState<SpinnerNetData>,
        context: ReduceContext,
    ): Transition<TableState<SpinnerNetData>> {
        val next = spinner.reduce(state.data.spin, SpinnerAction.Next, context)
        val moves = state.data.moves + 1
        val moved = state.copy(data = SpinnerNetData(next.state, moves), step = "card:$moves")
        return Transition(moved.copy(finished = next.state.finished), next.effects)
    }

    private fun filled(card: Card, names: List<String>): LocalizedText = LocalizedText(
        NameTemplate.render(card.text[Language.HU], names, hungarian = true),
        NameTemplate.render(card.text[Language.EN], names, hungarian = false),
    )

    override fun render(state: TableState<SpinnerNetData>, viewer: PlayerId?): TableView {
        val spin = state.data.spin
        val card = spin.card!!
        val rules = spin.activeRules.map { rule ->
            val text = filled(rule.card, rule.names)
            Line(text("${text.hu} (még ${rule.roundsLeft})", "${text.en} (${rule.roundsLeft} more)"))
        }
        return table(state, title = filled(card, spin.cast.map { it.name })).copy(
            info = text("Aki iszik, arra koppintsatok.", "Tap whoever drinks."),
            status = same("${spin.round}/${spin.totalRounds}"),
            choices = state.players.map { same(if (it.id in spin.selected) "✓ ${it.name}" else it.name) },
            board = rules,
        )
    }
}
