package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Heat
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId

object VoteRules {
    /** Names are shown next to the answers. */
    const val BRAVE = "brave"
}

data class VoteData(val deck: List<Card>, val brave: Boolean, val replies: Map<PlayerId, Int> = emptyMap())

/** One card, one anonymous vote each; subclasses say what the choices are and who drinks. */
abstract class VoteGame(private val cards: List<Card>) : TableGame<VoteData>() {
    override fun swap(state: TableState<VoteData>, context: ReduceContext): VoteData? {
        val cards = state.data.deck.swapped(state.round)?.takeIf { state.step == "vote" } ?: return null
        return state.data.copy(deck = cards)
    }

    protected abstract fun options(state: TableState<VoteData>): List<hu.partygames.core.content.LocalizedText>

    protected abstract fun losers(state: TableState<VoteData>, replies: Map<PlayerId, Int>): Set<PlayerId>

    protected open fun card(state: TableState<VoteData>) = state.data.deck.of(state.round).text

    override fun deal(context: SetupContext): Pair<VoteData, Int> {
        val deck = cards.dealt(context, context.rules.number(TableRules.ROUNDS))
        val brave = rules.settings.any { it.key == VoteRules.BRAVE } && context.rules.flag(VoteRules.BRAVE)
        return VoteData(deck, brave) to minOf(context.rules.number(TableRules.ROUNDS), deck.size)
    }

    override fun open(state: TableState<VoteData>, context: ReduceContext) =
        Opening(state.data.copy(replies = emptyMap()), "vote")

    override fun expected(state: TableState<VoteData>): Set<PlayerId> =
        if (state.step == "vote") state.ids.toSet() else emptySet()

    override fun accepts(state: TableState<VoteData>, player: PlayerId, values: List<String>): Boolean =
        values.choice(options(state).size) != null

    override fun resolve(state: TableState<VoteData>, context: ReduceContext): Transition<TableState<VoteData>> {
        val replies = state.inputs.mapValues { it.value.first().toInt() }
        return state.copy(data = state.data.copy(replies = replies), step = "reveal")
            .becomes(penalties(losers(state, replies), 1))
    }

    override fun render(state: TableState<VoteData>, viewer: PlayerId?): TableView {
        val view = table(state, title = card(state))
        if (state.step == "vote") {
            val choices = options(state)
            return view.copy(task = Task.Pick(choices), board = choices.map { Line(it) })
        }
        val replies = state.data.replies
        return view.copy(
            board = options(state).mapIndexed { index, option ->
                val who = replies.filterValues { it == index }.keys
                val label = text("${option.hu}: ${who.size}", "${option.en}: ${who.size}")
                val names = if (state.data.brave && who.isNotEmpty()) listOf(same(state.names(who))) else emptyList()
                Line(
                    label,
                    names,
                    strong = who.isNotEmpty() && who.size == replies.values.groupingBy { it }
                        .eachCount().values.max(),
                )
            },
        )
    }
}

class NeverNet(cards: List<Card>) : VoteGame(cards) {
    override val meta = meta("never-have-i-ever", 2)
    override val rules =
        schema(rounds(5, 10, 20, default = 10), RuleSetting.Toggle(VoteRules.BRAVE, false), Heat.setting)

    override fun options(state: TableState<VoteData>) =
        listOf(text("Már csináltam", "I have"), text("Még soha", "I never have"))

    override fun losers(state: TableState<VoteData>, replies: Map<PlayerId, Int>) = replies.filterValues {
        it == 0
    }.keys
}

class MostLikelyNet(cards: List<Card>) : VoteGame(cards) {
    override val meta = meta("most-likely", 3)
    override val rules =
        schema(rounds(5, 10, 20, default = 10), RuleSetting.Toggle(VoteRules.BRAVE, false), Heat.setting)

    override fun options(state: TableState<VoteData>) = state.players.map { same(it.name) }

    override fun losers(state: TableState<VoteData>, replies: Map<PlayerId, Int>) =
        replies.values.mostChosen().map { state.ids[it] }.toSet()
}

class EitherNet(cards: List<Card>) : VoteGame(cards) {
    override val meta = meta("would-you-rather", 3)
    override val rules =
        schema(rounds(5, 10, 20, default = 10), RuleSetting.Toggle(VoteRules.BRAVE, true), Heat.setting)

    override fun card(state: TableState<VoteData>) = text("Ezt vagy azt?", "Would you rather…?")

    override fun options(state: TableState<VoteData>) = state.data.deck.of(state.round).parts()

    /** The smaller side drinks; a tie is nobody's loss. */
    override fun losers(state: TableState<VoteData>, replies: Map<PlayerId, Int>): Set<PlayerId> {
        val sides = (0..1).map { side -> replies.filterValues { it == side }.keys }
        return if (sides[0].size == sides[1].size) emptySet() else sides.minBy { it.size }
    }
}
