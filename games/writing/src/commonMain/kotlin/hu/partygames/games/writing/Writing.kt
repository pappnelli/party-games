package hu.partygames.games.writing

import hu.partygames.core.content.Card
import hu.partygames.core.content.Heat
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.GameDefinition
import hu.partygames.core.engine.GameMeta
import hu.partygames.core.engine.GameView
import hu.partygames.core.engine.Redraws
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSchema
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.plusPoints
import hu.partygames.core.engine.toggle
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId

enum class WritingPhase { WRITE, GUESS, REVEAL }

/** What one player typed in secret. */
data class Entry(val author: PlayerId, val lines: List<String>)

data class WritingState(
    override val players: List<Player>,
    /** Writing idea shown to the writers. */
    val prompt: Card?,
    /** Whose turn it is to type. */
    val writer: Int = 0,
    val writing: Boolean = false,
    val entries: List<Entry> = emptyList(),
    /** Reading order and, within an entry, the order of its lines. */
    val order: List<Int> = emptyList(),
    val shuffles: List<List<Int>> = emptyList(),
    val index: Int = 0,
    /** Players who guessed right this time. */
    val right: Set<PlayerId> = emptySet(),
    val phase: WritingPhase = WritingPhase.WRITE,
    override val scores: Map<PlayerId, Int> = emptyMap(),
    override val finished: Boolean = false,
    val spare: List<Card> = emptyList(),
) : GameView {
    val entry: Entry? get() = order.getOrNull(index)?.let { entries[it] }

    /** Positions of the current entry's lines in the order they are shown. */
    val lineOrder: List<Int> get() = order.getOrNull(index)?.let { shuffles[it] }.orEmpty()
    val author: Player? get() = players.firstOrNull { it.id == entry?.author }
}

sealed interface WritingAction {
    data object Start : WritingAction
    data class Submit(val lines: List<String>) : WritingAction
    data object Reveal : WritingAction
    data class Toggle(val player: PlayerId) : WritingAction
    data object Next : WritingAction
    data object End : WritingAction
}

/**
 * Everyone types something in secret, then the entries are read one by one and guessed.
 * With one line it is "Who said it?", with three it is "Two truths and a lie" (the lie is typed last).
 */
class WritingGame(private val id: String, private val cards: List<Card>, val lines: Int) :
    GameDefinition<WritingState, WritingAction, WritingState>,
    Redraws<WritingState> {
    /**
     * Another question while nobody has answered yet. A topic for statements about oneself is only a help,
     * so every writer may ask for another.
     */
    override fun redraw(state: WritingState, context: ReduceContext): WritingState? {
        val next = state.spare.firstOrNull()
        val open = state.phase == WritingPhase.WRITE && (lines > 1 || state.entries.isEmpty())
        if (next == null || state.finished || !open) return null
        return state.copy(prompt = next, spare = state.spare.drop(1) + listOfNotNull(state.prompt))
    }

    override val meta = GameMeta(id = id, minPlayers = 3, maxPlayers = 12)

    override val rules = RuleSchema(listOf(Heat.steady))

    override fun setup(context: SetupContext): WritingState {
        val deck = cards.dealt(context, 1)
        return WritingState(players = context.players, prompt = deck.firstOrNull(), spare = deck.drop(1))
    }

    // A flat table of "this action in this phase"; splitting it would only hide the rules.
    @Suppress("CyclomaticComplexMethod")
    override fun reduce(state: WritingState, action: WritingAction, context: ReduceContext): Transition<WritingState> {
        if (state.finished) return Transition(state)
        val phase = state.phase
        return when {
            action == WritingAction.End -> Transition(state.copy(finished = true))

            action == WritingAction.Start && phase == WritingPhase.WRITE -> Transition(state.copy(writing = true))

            action is WritingAction.Submit && state.writing -> Transition(submit(state, action.lines, context))

            action == WritingAction.Reveal && phase == WritingPhase.GUESS ->
                Transition(state.copy(phase = WritingPhase.REVEAL))

            action is WritingAction.Toggle && phase == WritingPhase.REVEAL && action.player != state.entry?.author ->
                Transition(state.copy(right = state.right.toggle(action.player)))

            action == WritingAction.Next && phase == WritingPhase.REVEAL -> Transition(next(state))

            else -> Transition(state)
        }
    }

    private fun submit(state: WritingState, typed: List<String>, context: ReduceContext): WritingState {
        if (typed.size != lines || typed.any { it.isBlank() }) return state
        val entries = state.entries + Entry(state.players[state.writer].id, typed.map { it.trim() })
        return if (entries.size < state.players.size) {
            state.copy(entries = entries, writer = state.writer + 1, writing = false)
        } else {
            state.copy(
                entries = entries,
                writing = false,
                order = entries.indices.shuffled(context.random),
                shuffles = entries.map { (0 until lines).shuffled(context.random) },
                phase = WritingPhase.GUESS,
            )
        }
    }

    /** A point for everyone who was right; if nobody was, two for the author. */
    private fun next(state: WritingState): WritingState {
        val author = state.entry?.author ?: return state
        val scores = if (state.right.isEmpty()) {
            state.scores.plusPoints(author, 2)
        } else {
            state.right.fold(state.scores) { scores, id -> scores.plusPoints(id, 1) }
        }
        val last = state.index + 1 >= state.order.size
        return state.copy(
            scores = scores,
            right = emptySet(),
            index = if (last) state.index else state.index + 1,
            phase = WritingPhase.GUESS,
            finished = last,
        )
    }

    /** Nobody may see what others typed while writing is still going on. */
    override fun publicView(state: WritingState) =
        if (state.phase == WritingPhase.WRITE) state.copy(entries = emptyList()) else state

    override fun playerView(state: WritingState, player: PlayerId) = publicView(state)
}
