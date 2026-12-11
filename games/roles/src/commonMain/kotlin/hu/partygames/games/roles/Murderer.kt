package hu.partygames.games.roles

import hu.partygames.core.engine.GameDefinition
import hu.partygames.core.engine.GameMeta
import hu.partygames.core.engine.GameView
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSchema
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.engine.plusPoints
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId

object MurdererRules {
    const val MURDERERS = "murderers"
    const val DOCTOR = "doctor"
    const val DETECTIVE = "detective"
}

enum class SecretRole { MURDERER, DOCTOR, DETECTIVE, VILLAGER }

/** The phone is the narrator: it tells who opens their eyes and records what they choose. */
enum class MurderPhase { DEAL, KILL, SAVE, CHECK, CHECKED, DAWN, RESULT }

data class MurdererState(
    override val players: List<Player>,
    val roles: Map<PlayerId, SecretRole>,
    val dealing: Dealing = Dealing(),
    val out: Set<PlayerId> = emptySet(),
    val target: PlayerId? = null,
    /** Who died in the last night, if anyone. */
    val victim: Player? = null,
    val checkedMurderer: Boolean = false,
    val night: Int = 1,
    val phase: MurderPhase = MurderPhase.DEAL,
    val murderersWon: Boolean = false,
    override val scores: Map<PlayerId, Int> = emptyMap(),
    override val finished: Boolean = false,
) : GameView {
    val alive: List<Player> get() = players.filter { it.id !in out }
}

sealed interface MurdererAction {
    data object Peek : MurdererAction
    data object Hide : MurdererAction

    /** Chooses a player in the current night step. */
    data class Choose(val player: PlayerId) : MurdererAction
    data object Sleep : MurdererAction

    /** The village votes someone out, or nobody. */
    data class Vote(val player: PlayerId?) : MurdererAction
    data object End : MurdererAction
}

// One small function per narrator step.
@Suppress("TooManyFunctions")
class Murderer : GameDefinition<MurdererState, MurdererAction, MurdererState> {
    override val meta = GameMeta(id = "murderer", minPlayers = 5, maxPlayers = 20)

    override val rules = RuleSchema(
        listOf(
            RuleSetting.Choice(MurdererRules.MURDERERS, listOf(1, 2, 3), default = 1),
            RuleSetting.Toggle(MurdererRules.DOCTOR, enabledByDefault = true),
            RuleSetting.Toggle(MurdererRules.DETECTIVE, enabledByDefault = true),
        ),
    )

    override fun setup(context: SetupContext): MurdererState {
        // Murderers must stay clearly outnumbered at the start.
        val murderers = minOf(context.rules.number(MurdererRules.MURDERERS), (context.players.size - 1) / 3)
            .coerceAtLeast(1)
        val special = List(murderers) { SecretRole.MURDERER } +
            listOfNotNull(
                SecretRole.DOCTOR.takeIf { context.rules.flag(MurdererRules.DOCTOR) },
                SecretRole.DETECTIVE.takeIf { context.rules.flag(MurdererRules.DETECTIVE) },
            )
        val deck = special + List(context.players.size - special.size) { SecretRole.VILLAGER }
        val roles = context.players.map { it.id }.zip(deck.shuffled(context.random)).toMap()
        return MurdererState(players = context.players, roles = roles)
    }

    // A flat table of "this action in this phase"; splitting it would only hide the rules.
    @Suppress("CyclomaticComplexMethod")
    override fun reduce(
        state: MurdererState,
        action: MurdererAction,
        context: ReduceContext,
    ): Transition<MurdererState> {
        if (state.finished) return Transition(state)
        val phase = state.phase
        return when {
            action == MurdererAction.End -> Transition(state.copy(finished = true))

            action == MurdererAction.Peek && phase == MurderPhase.DEAL ->
                Transition(state.copy(dealing = state.dealing.show()))

            action == MurdererAction.Hide && phase == MurderPhase.DEAL && state.dealing.showing ->
                Transition(hide(state))

            action is MurdererAction.Choose -> Transition(choose(state, action.player))

            action == MurdererAction.Sleep && phase == MurderPhase.CHECKED -> Transition(dawn(state))

            action is MurdererAction.Vote && phase == MurderPhase.DAWN -> vote(state, action.player)

            // From the result screen, ending the game is the only way on.
            else -> Transition(state)
        }
    }

    private fun hide(state: MurdererState): MurdererState {
        val next = state.dealing.hide(state.players)
        return if (next == null) state.copy(phase = MurderPhase.KILL) else state.copy(dealing = next)
    }

    private fun choose(state: MurdererState, id: PlayerId): MurdererState {
        if (state.alive.none { it.id == id }) return state
        return when (state.phase) {
            MurderPhase.KILL -> afterKill(state.copy(target = id))

            MurderPhase.SAVE -> afterSave(if (id == state.target) state.copy(target = null) else state)

            MurderPhase.CHECK -> state.copy(
                checkedMurderer = state.roles[id] == SecretRole.MURDERER,
                phase = MurderPhase.CHECKED,
            )

            else -> state
        }
    }

    // A dead doctor or detective is still "woken", so the narration gives nothing away.
    private fun afterKill(state: MurdererState) = if (SecretRole.DOCTOR in state.roles.values) {
        state.copy(phase = MurderPhase.SAVE)
    } else {
        afterSave(state)
    }

    private fun afterSave(state: MurdererState) = if (SecretRole.DETECTIVE in state.roles.values) {
        state.copy(phase = MurderPhase.CHECK)
    } else {
        dawn(state)
    }

    private fun dawn(state: MurdererState): MurdererState {
        val victim = state.players.firstOrNull { it.id == state.target }
        val out = if (victim == null) state.out else state.out + victim.id
        val morning = state.copy(out = out, victim = victim, target = null, phase = MurderPhase.DAWN)
        return winner(morning)?.let { over(morning, it) } ?: morning
    }

    private fun vote(state: MurdererState, id: PlayerId?): Transition<MurdererState> {
        if (id != null && state.alive.none { it.id == id }) return Transition(state)
        val voted = state.copy(out = if (id == null) state.out else state.out + id, victim = null)
        val murderersWin = winner(voted)
        val night = voted.copy(night = voted.night + 1, phase = MurderPhase.KILL)
        val losers = voted.roles.filterValues { (it == SecretRole.MURDERER) != murderersWin }.keys
        val next = if (murderersWin == null) night else over(voted, murderersWin)
        return Transition(next, if (murderersWin == null) emptyList() else penalties(losers, 2))
    }

    /** True: murderers win, false: the village wins, null: the game goes on. */
    private fun winner(state: MurdererState): Boolean? {
        val murderers = state.alive.count { state.roles[it.id] == SecretRole.MURDERER }
        return when {
            murderers == 0 -> false
            murderers * 2 >= state.alive.size -> true
            else -> null
        }
    }

    private fun over(state: MurdererState, murderersWin: Boolean): MurdererState {
        val winners = state.roles.filterValues { (it == SecretRole.MURDERER) == murderersWin }.keys
        return state.copy(
            murderersWon = murderersWin,
            phase = MurderPhase.RESULT,
            scores = winners.fold(state.scores) { scores, id -> scores.plusPoints(id, 1) },
        )
    }

    override fun publicView(state: MurdererState): MurdererState = when {
        state.phase == MurderPhase.DEAL && state.dealing.showing ->
            playerView(state, state.dealing.peeker(state.players).id)

        state.phase == MurderPhase.RESULT -> state

        else -> state.copy(roles = emptyMap(), target = null)
    }

    /** Murderers recognise each other. */
    override fun playerView(state: MurdererState, player: PlayerId): MurdererState {
        val mine = state.roles[player]
        val visible = state.roles.filter { (id, role) ->
            id == player || (mine == SecretRole.MURDERER && role == SecretRole.MURDERER)
        }
        return state.copy(roles = visible, target = null)
    }
}
