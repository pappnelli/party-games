package hu.partygames.games.quick

import hu.partygames.core.content.Card
import hu.partygames.core.content.Grade
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.GameDefinition
import hu.partygames.core.engine.GameMeta
import hu.partygames.core.engine.GameView
import hu.partygames.core.engine.Redraws
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSchema
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.nextCard
import hu.partygames.core.engine.penalties
import hu.partygames.core.engine.plusPoints
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId

object BombRules {
    const val ROUNDS = "rounds"
    const val MODE = "mode"
    const val FUSE = "fuse"
    const val CATEGORY = 0
    const val SYLLABLE = 1
}

enum class BombPhase { READY, TICKING, BOOM }

data class BombState(
    override val players: List<Player>,
    val deck: List<Card>,
    val holderIndex: Int,
    val round: Int = 1,
    val totalRounds: Int,
    val mode: Int,
    val fuse: Int,
    val fuseMillis: Long = 0,
    val phase: BombPhase = BombPhase.READY,
    override val finished: Boolean = false,
) : GameView {
    val holder: Player get() = players[holderIndex]
    val prompt: Card? get() = deck.firstOrNull()
}

sealed interface BombAction {
    data object Light : BombAction
    data object Pass : BombAction
    data object Explode : BombAction
    data object Next : BombAction
    data object End : BombAction
}

/** Say a word and pass the phone before the hidden timer runs out. */
class Bomb(private val cards: List<Card>) :
    GameDefinition<BombState, BombAction, BombState>,
    Redraws<BombState> {
    override fun redraw(state: BombState, context: ReduceContext) =
        state.copy(deck = state.deck.nextCard()).takeIf { !state.finished && state.phase == BombPhase.READY }

    override val meta = GameMeta(id = "bomb", minPlayers = 2, maxPlayers = 20)

    override val rules = RuleSchema(
        listOf(
            RuleSetting.Choice(BombRules.MODE, listOf(BombRules.CATEGORY, BombRules.SYLLABLE), BombRules.CATEGORY),
            RuleSetting.Choice(BombRules.FUSE, listOf(0, 1, 2), default = 1),
            RuleSetting.Choice(BombRules.ROUNDS, listOf(3, 6, 10), default = 6),
            Grade.setting,
        ),
    )

    override fun setup(context: SetupContext): BombState {
        val mode = context.rules.number(BombRules.MODE)
        val tag = if (mode == BombRules.SYLLABLE) "syllable" else "category"
        val deck = cards.filter { tag in it.tags }.dealt(context, context.rules.number(BombRules.ROUNDS))
        return BombState(
            players = context.players,
            deck = deck,
            holderIndex = context.random.nextInt(context.players.size),
            totalRounds = minOf(context.rules.number(BombRules.ROUNDS), deck.size),
            mode = mode,
            fuse = context.rules.number(BombRules.FUSE),
            finished = deck.isEmpty(),
        )
    }

    override fun reduce(state: BombState, action: BombAction, context: ReduceContext): Transition<BombState> {
        if (state.finished) return Transition(state)
        val ticking = state.phase == BombPhase.TICKING
        return when {
            action == BombAction.End -> Transition(state.copy(finished = true))

            action == BombAction.Light && state.phase == BombPhase.READY -> {
                val seconds = FUSE_SECONDS[state.fuse].random(context.random)
                Transition(state.copy(phase = BombPhase.TICKING, fuseMillis = seconds * 1000L))
            }

            action == BombAction.Pass && ticking ->
                Transition(state.copy(holderIndex = (state.holderIndex + 1) % state.players.size))

            action == BombAction.Explode && ticking ->
                Transition(state.copy(phase = BombPhase.BOOM), penalties(listOf(state.holder.id), 3))

            action == BombAction.Next && state.phase == BombPhase.BOOM -> Transition(next(state))

            else -> Transition(state)
        }
    }

    private fun next(state: BombState): BombState {
        val rest = state.deck.drop(1)
        return state.copy(
            deck = rest,
            phase = BombPhase.READY,
            round = minOf(state.round + 1, state.totalRounds),
            finished = state.round >= state.totalRounds || rest.isEmpty(),
        )
    }

    override fun publicView(state: BombState) = state

    override fun playerView(state: BombState, player: PlayerId) = state

    companion object {
        /** Seconds a short, a medium and a long fuse may burn. */
        val FUSE_SECONDS = listOf(10..30, 20..60, 45..100)
    }
}
