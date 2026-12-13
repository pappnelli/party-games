package hu.partygames.games.online.table

import hu.partygames.core.engine.GameDefinition
import hu.partygames.core.engine.GameMeta
import hu.partygames.core.engine.GameView
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSchema
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId

object DuelKeeperRules {
    /** Lives everybody starts with; the captain has one more. */
    const val LIFE = "life"
}

private const val MIN_PLAYERS = 4
private const val MAX_PLAYERS = 8
private const val DEFAULT_LIFE = 4
private const val MAX_LIFE = 9

data class DuelKeeperState(
    val players: List<Player>,
    /** Hidden sides, in the order of the players. */
    val roles: List<DuelRole>,
    val lives: List<Int>,
    /** How many players have already looked at their side. */
    val peeked: Int = 0,
    val showing: Boolean = false,
    val finished: Boolean = false,
) {
    /** Sides that have won; empty while the fight goes on. */
    val winners: Set<DuelRole>
        get() = winnersAmong(roles.filterIndexed { seat, _ -> lives[seat] > 0 })
}

data class DuelKeeperView(
    override val players: List<Player>,
    val lives: List<Int>,
    /** The sides everybody may know: the captain's and the fallen players'; all of them at the end. */
    val roles: List<DuelRole?>,
    /** Who is to look at their side now; null once everybody has. */
    val peeker: Player?,
    /** The peeker's side while it is on the screen. */
    val secret: DuelRole?,
    val winners: Set<DuelRole>,
    override val finished: Boolean,
    override val scores: Map<PlayerId, Int>,
) : GameView

sealed interface DuelKeeperAction {
    data object Peek : DuelKeeperAction
    data object Hide : DuelKeeperAction
    data class Hurt(val player: PlayerId) : DuelKeeperAction
    data class Heal(val player: PlayerId) : DuelKeeperAction
    data object End : DuelKeeperAction
}

/** The companion of a hidden-side card fight played with real cards: deals the sides and counts lives. */
class DuelKeeper : GameDefinition<DuelKeeperState, DuelKeeperAction, DuelKeeperView> {
    override val meta = GameMeta("duel-companion", MIN_PLAYERS, MAX_PLAYERS)

    override val rules = RuleSchema(
        listOf(RuleSetting.Choice(DuelKeeperRules.LIFE, listOf(3, DEFAULT_LIFE, 5), DEFAULT_LIFE)),
    )

    override fun setup(context: SetupContext): DuelKeeperState {
        val roles = duelRoles(context.players.size).shuffled(context.random)
        val life = context.rules.number(DuelKeeperRules.LIFE)
        return DuelKeeperState(
            players = context.players,
            roles = roles,
            lives = roles.map { if (it == DuelRole.CAPTAIN) life + 1 else life },
        )
    }

    override fun reduce(
        state: DuelKeeperState,
        action: DuelKeeperAction,
        context: ReduceContext,
    ): Transition<DuelKeeperState> {
        if (state.finished) return Transition(state)
        val dealt = state.peeked == state.players.size
        return when (action) {
            DuelKeeperAction.End -> Transition(state.copy(finished = true))
            DuelKeeperAction.Peek -> Transition(state.copy(showing = !dealt))
            DuelKeeperAction.Hide -> Transition(hide(state))
            is DuelKeeperAction.Hurt -> if (dealt) change(state, action.player, -1) else Transition(state)
            is DuelKeeperAction.Heal -> if (dealt) change(state, action.player, 1) else Transition(state)
        }
    }

    private fun hide(state: DuelKeeperState) =
        if (state.showing) state.copy(showing = false, peeked = state.peeked + 1) else state

    private fun change(state: DuelKeeperState, player: PlayerId, by: Int): Transition<DuelKeeperState> {
        val seat = state.players.indexOfFirst { it.id == player }
        if (seat < 0) return Transition(state)
        val before = state.lives[seat]
        val after = (before + by).coerceIn(0, MAX_LIFE)
        val next = state.copy(lives = state.lives.mapIndexed { index, life -> if (index == seat) after else life })
        val fell = before > 0 && after == 0
        return Transition(next, if (fell) penalties(listOf(player), 1) else emptyList())
    }

    override fun publicView(state: DuelKeeperState): DuelKeeperView {
        val winners = state.winners
        val over = state.finished || winners.isNotEmpty()
        return DuelKeeperView(
            players = state.players,
            lives = state.lives,
            roles = state.roles.mapIndexed { seat, role ->
                role.takeIf { over || it == DuelRole.CAPTAIN || state.lives[seat] == 0 }
            },
            peeker = state.players.getOrNull(state.peeked),
            secret = state.roles.getOrNull(state.peeked)?.takeIf { state.showing },
            winners = winners,
            finished = state.finished,
            scores = if (state.finished) {
                state.players.indices.filter { state.roles[it] in winners }.associate { state.players[it].id to 1 }
            } else {
                emptyMap()
            },
        )
    }

    override fun playerView(state: DuelKeeperState, player: PlayerId) = publicView(state)
}
