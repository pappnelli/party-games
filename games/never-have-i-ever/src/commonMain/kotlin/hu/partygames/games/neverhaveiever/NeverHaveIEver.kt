package hu.partygames.games.neverhaveiever

import hu.partygames.core.content.Card
import hu.partygames.core.content.Heat
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.Effect
import hu.partygames.core.engine.GameDefinition
import hu.partygames.core.engine.GameMeta
import hu.partygames.core.engine.GameView
import hu.partygames.core.engine.Redraws
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSchema
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.model.Consequence
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId

object NhieRules {
    const val ROUNDS = "rounds"
    const val WEIGHT = "weight"
    const val STORY = "story"
}

data class NhieState(
    val players: List<Player>,
    val upcoming: List<Card>,
    val card: Card?,
    val round: Int,
    val totalRounds: Int,
    val readerIndex: Int,
    val confessed: Set<PlayerId>,
    val weight: Int,
    val storyMode: Boolean,
) {
    val finished: Boolean get() = card == null
}

sealed interface NhieAction {
    data class ToggleConfessed(val player: PlayerId) : NhieAction
    data object FinishRound : NhieAction
    data object SkipCard : NhieAction
    data object EndGame : NhieAction
}

data class NhieView(
    override val players: List<Player>,
    val statement: LocalizedText?,
    val reader: Player,
    val round: Int,
    val totalRounds: Int,
    val confessed: Set<PlayerId>,
    val storyMode: Boolean,
) : GameView {
    override val finished: Boolean get() = statement == null
}

/** Also drives other "pick the players who..." decks, e.g. "Who is most likely to". */
class NeverHaveIEver(private val deck: List<Card>, id: String = "never-have-i-ever", minPlayers: Int = 2) :
    GameDefinition<NhieState, NhieAction, NhieView>,
    Redraws<NhieState> {
    override fun redraw(state: NhieState, context: ReduceContext): NhieState? {
        val card = state.card
        val next = state.upcoming.firstOrNull()
        if (card == null || next == null || state.confessed.isNotEmpty()) return null
        return state.copy(card = next, upcoming = state.upcoming.drop(1) + card)
    }

    override val meta = GameMeta(id = id, minPlayers = minPlayers, maxPlayers = 20)

    override val rules = RuleSchema(
        listOf(
            RuleSetting.Choice(NhieRules.ROUNDS, options = listOf(10, 20, 40), default = 20),
            RuleSetting.Choice(NhieRules.WEIGHT, options = listOf(1, 2, 3), default = 1),
            RuleSetting.Toggle(NhieRules.STORY, enabledByDefault = false),
            Heat.setting,
        ),
    )

    override fun setup(context: SetupContext): NhieState {
        val cards = deck.dealt(context, context.rules.number(NhieRules.ROUNDS))
        return NhieState(
            players = context.players,
            upcoming = cards.drop(1),
            card = cards.firstOrNull(),
            round = 1,
            totalRounds = minOf(context.rules.number(NhieRules.ROUNDS), cards.size),
            readerIndex = 0,
            confessed = emptySet(),
            weight = context.rules.number(NhieRules.WEIGHT),
            storyMode = context.rules.flag(NhieRules.STORY),
        )
    }

    override fun reduce(state: NhieState, action: NhieAction, context: ReduceContext): Transition<NhieState> {
        if (state.finished) return Transition(state)
        return when (action) {
            is NhieAction.ToggleConfessed -> Transition(toggle(state, action.player))

            NhieAction.FinishRound -> finishRound(state)

            NhieAction.SkipCard -> Transition(
                state.copy(
                    card = state.upcoming.firstOrNull(),
                    upcoming = state.upcoming.drop(1),
                    confessed = emptySet(),
                ),
            )

            NhieAction.EndGame -> Transition(state.copy(card = null))
        }
    }

    // There are no secrets in the single-phone game, except the order of the deck.
    override fun publicView(state: NhieState) = NhieView(
        players = state.players,
        statement = state.card?.text,
        reader = state.players[state.readerIndex],
        round = state.round,
        totalRounds = state.totalRounds,
        confessed = state.confessed,
        storyMode = state.storyMode,
    )

    override fun playerView(state: NhieState, player: PlayerId) = publicView(state)

    private fun toggle(state: NhieState, player: PlayerId): NhieState {
        if (state.players.none { it.id == player }) return state
        val confessed = if (player in state.confessed) state.confessed - player else state.confessed + player
        return state.copy(confessed = confessed)
    }

    private fun finishRound(state: NhieState): Transition<NhieState> {
        val effects = state.confessed.map { Effect.Penalize(Consequence(it, state.weight)) }
        val last = state.round >= state.totalRounds
        val next = state.copy(
            card = if (last) null else state.upcoming.firstOrNull(),
            upcoming = state.upcoming.drop(1),
            round = if (last) state.round else state.round + 1,
            readerIndex = (state.readerIndex + 1) % state.players.size,
            confessed = emptySet(),
        )
        return Transition(next, effects)
    }
}
