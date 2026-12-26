package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.model.PlayerId
import hu.partygames.games.cards.CardRuleType
import hu.partygames.games.cards.KingsCup
import hu.partygames.games.cards.KingsCupAction
import hu.partygames.games.cards.KingsCupState
import hu.partygames.games.cards.KingsCupTexts
import hu.partygames.games.cards.PlayingCard

private const val KINGS = 4
private const val MAX_RULE = 80

data class KingsNetData(val game: KingsCupState, val moves: Int = 0)

/**
 * King's Cup over several phones: whose turn it is draws on their own phone and makes the choice the card
 * asks for. Steps "draw:N", "choose:N", "rule:N", "card:N".
 */
@Suppress("TooManyFunctions") // One function per hook of the template.
class KingsCupNet : TableGame<KingsNetData>() {
    private val cup = KingsCup()
    override val meta = cup.meta
    override val rules = cup.rules

    override fun deal(context: SetupContext) = KingsNetData(cup.setup(context)) to 1

    override fun open(state: TableState<KingsNetData>, context: ReduceContext) = Opening(state.data, "draw:0")

    private fun TableState<KingsNetData>.kind() = step.substringBefore(':')

    private fun TableState<KingsNetData>.to(kind: String, game: KingsCupState) =
        copy(data = KingsNetData(game, data.moves + 1), step = "$kind:${data.moves + 1}")

    override fun expected(state: TableState<KingsNetData>): Set<PlayerId> =
        if (state.kind() == "card") emptySet() else setOf(state.data.game.drawer.id)

    override fun accepts(state: TableState<KingsNetData>, player: PlayerId, values: List<String>): Boolean =
        when (state.kind()) {
            "rule" -> values.firstOrNull()?.isNotBlank() == true
            "choose" -> values.choice(state.players.size) != null
            else -> values.choice(1) != null
        }

    override fun resolve(
        state: TableState<KingsNetData>,
        context: ReduceContext,
    ): Transition<TableState<KingsNetData>> {
        val game = state.data.game
        val reply = state.inputs[game.drawer.id]?.first()
        fun after(action: KingsCupAction) = cup.reduce(game, action, context).state
        return when (state.kind()) {
            "draw" -> {
                val drawn = after(KingsCupAction.Draw)
                val next = when (drawn.type) {
                    CardRuleType.CHOSEN_DRINK -> "choose"
                    CardRuleType.NEW_RULE -> "rule"
                    else -> "card"
                }
                state.to(next, drawn).becomes()
            }

            "choose" -> {
                val chosen = reply?.toIntOrNull()?.let { after(KingsCupAction.Toggle(state.ids[it])) } ?: game
                state.to("card", chosen).becomes()
            }

            else -> {
                val added = reply?.let { after(KingsCupAction.AddRule(it.take(MAX_RULE))) } ?: game
                state.to("card", added).becomes()
            }
        }
    }

    override fun proceed(
        state: TableState<KingsNetData>,
        context: ReduceContext,
    ): Transition<TableState<KingsNetData>> {
        val next = cup.reduce(state.data.game, KingsCupAction.Next, context)
        val moved = state.to("draw", next.state)
        return Transition(moved.copy(finished = next.state.finished), next.effects)
    }

    private fun wording(game: KingsCupState, rank: Int): LocalizedText =
        game.texts[rank]?.let(::same) ?: KingsCupTexts[rank - 1]

    /** The lasting roles and the rules the players have made up. */
    private fun inForce(game: KingsCupState): List<Line> {
        val roles = game.roles.map { (rank, player) ->
            val rule = wording(game, rank)
            val head = "${PlayingCard.RANKS[rank - 1]} · ${player.name}"
            Line(text("$head: ${rule.hu}", "$head: ${rule.en}"))
        }
        return roles + game.houseRules.map { Line(same("• $it")) }
    }

    override fun render(state: TableState<KingsNetData>, viewer: PlayerId?): TableView {
        val game = state.data.game
        val name = game.drawer.name
        val status = text(
            "Királyok: ${game.kings}/$KINGS · Lapok: ${game.cardsLeft}",
            "Kings: ${game.kings}/$KINGS · Cards: ${game.cardsLeft}",
        )
        val card = game.card
        val title = card?.let { cardTitle(it, name) } ?: text("$name húz", "$name draws")
        val view = table(state, title = title, info = card?.let { wording(game, it.rank) })
            .copy(status = status, board = inForce(game))
        val mine = viewer == game.drawer.id
        val task = when {
            !mine -> null
            state.kind() == "draw" -> Task.Pick(listOf(text("Húzok", "Draw")))
            state.kind() == "choose" -> Task.Pick(state.players.map { same(it.name) })
            state.kind() == "rule" -> Task.Write(listOf(text("Az új szabály", "The new rule")), MAX_RULE)
            else -> null
        }
        return view.copy(task = task)
    }
}

private fun cardTitle(card: PlayingCard, name: String): LocalizedText {
    val words = CardStyle.FRENCH.name(card)
    return text("${words.hu}: $name", "${words.en}: $name")
}
