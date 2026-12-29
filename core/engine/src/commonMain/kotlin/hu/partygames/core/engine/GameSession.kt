package hu.partygames.core.engine

import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.core.model.Scoreboard
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the UI sees; it does not know whether the game runs locally or on a server. */
interface GameSession<A : Any, V : Any> {
    val view: StateFlow<V>
    val scoreboard: StateFlow<Scoreboard>

    /** Players whose latest penalty crossed a water-break threshold. */
    val thirsty: StateFlow<Set<PlayerId>>

    /** What one player may see, secrets of their own included. */
    fun viewFor(player: PlayerId): V

    fun send(action: A)

    /** True while the card on screen may be traded for another. */
    val canRedraw: Boolean get() = false

    fun redraw() = Unit
}

/** Runs a game on this device, offline. Must be called from a single thread. */
class LocalGameSession<S : Any, A : Any, V : Any>(
    private val definition: GameDefinition<S, A, V>,
    players: List<Player>,
    private val profile: PartyProfile,
    ruleOverrides: Map<String, Int> = emptyMap(),
    ruleTexts: Map<String, String> = emptyMap(),
    seed: Long,
    private val clock: () -> Long = { 0 },
    facts: Map<PlayerId, Map<String, String>> = emptyMap(),
    teams: List<List<PlayerId>> = emptyList(),
) : GameSession<A, V> {
    private val random = Random(seed)
    private var state: S
    private val _actionLog = mutableListOf<A>()

    /** Seed + action log is enough to replay a whole game. */
    val actionLog: List<A> get() = _actionLog

    init {
        require(players.size in definition.meta.minPlayers..definition.meta.maxPlayers) {
            "${definition.meta.id} needs ${definition.meta.minPlayers}..${definition.meta.maxPlayers} players"
        }
        require(players.map { it.id }.toSet().size == players.size) { "Player ids must be unique" }
        state =
            definition.setup(
                SetupContext(
                    players,
                    profile,
                    definition.rules.resolve(ruleOverrides, ruleTexts),
                    random,
                    clock(),
                    facts,
                    teams,
                ),
            )
    }

    private val _view = MutableStateFlow(definition.publicView(state))
    private val _scoreboard = MutableStateFlow(Scoreboard())
    private val _thirsty = MutableStateFlow(emptySet<PlayerId>())

    override val view: StateFlow<V> = _view.asStateFlow()
    override val scoreboard: StateFlow<Scoreboard> = _scoreboard.asStateFlow()
    override val thirsty: StateFlow<Set<PlayerId>> = _thirsty.asStateFlow()

    override fun viewFor(player: PlayerId): V = definition.playerView(state, player)

    @Suppress("UNCHECKED_CAST")
    private val redraws = definition as? Redraws<S>

    // Asked with dice of its own, so that looking does not change how the game goes on.
    override val canRedraw: Boolean get() = redraws?.redraw(state, ReduceContext(Random(0), 0)) != null

    override fun redraw() {
        state = redraws?.redraw(state, ReduceContext(random, clock())) ?: return
        _view.value = definition.publicView(state)
    }

    override fun send(action: A) {
        _actionLog += action
        val transition = definition.reduce(state, action, ReduceContext(random, clock()))
        state = transition.state

        val before = _scoreboard.value
        val after = transition.effects.filterIsInstance<Effect.Penalize>()
            .fold(before) { board, effect -> board.apply(effect.consequence, profile) }
        _scoreboard.value = after
        if (transition.effects.isNotEmpty()) {
            _thirsty.value = after.sips.keys.filter { after.needsWater(it, before) }.toSet()
        }
        _view.value = definition.publicView(state)
    }
}
