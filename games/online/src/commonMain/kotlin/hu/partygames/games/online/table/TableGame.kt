package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.Effect
import hu.partygames.core.engine.GameDefinition
import hu.partygames.core.engine.Redraws
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.plusPoints
import hu.partygames.core.model.Language
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId

/** What every table game keeps; [data] is the game's own part. */
data class TableState<D : Any>(
    val players: List<Player>,
    val data: D,
    val step: String,
    val round: Int = 1,
    val totalRounds: Int,
    /** What has been sent in the current step. */
    val inputs: Map<PlayerId, List<String>> = emptyMap(),
    /** What each player is drawing in the current step. */
    val sheets: Map<PlayerId, List<Ink>> = emptyMap(),
    /** When each of those arrived, on the server's clock. */
    val times: Map<PlayerId, Long> = emptyMap(),
    val scores: Map<PlayerId, Int> = emptyMap(),
    val teamScore: Int? = null,
    val finished: Boolean = false,
    /** What players have typed so far, with the language of whoever typed it. */
    val typed: Map<String, Language> = emptyMap(),
) {
    val ids: List<PlayerId> get() = players.map { it.id }

    /** Whose turn it is when a game goes round the table. */
    val turn: Player get() = players[(round - 1) % players.size]

    fun name(id: PlayerId): String = players.first { it.id == id }.name

    fun names(ids: Iterable<PlayerId>): String = ids.joinToString { name(it) }

    fun plus(points: Map<PlayerId, Int>): TableState<D> =
        copy(scores = points.entries.fold(scores) { all, (player, value) -> all.plusPoints(player, value) })
}

/** The result of a step: the new state and who has to drink. */
fun <D : Any> TableState<D>.becomes(effects: List<Effect> = emptyList()) = Transition(this, effects)

/** A game's first step: its data and the name of the step. */
data class Opening<D : Any>(val data: D, val step: String)

/**
 * Rounds made of steps. In each step some players are asked for something; when all of them have
 * answered (or the host stops waiting) the game resolves the step. A step that asks nobody waits for
 * the host to move on.
 */
// The functions are the steps of the template; every game overrides only a few of them.
@Suppress("TooManyFunctions")
abstract class TableGame<D : Any> :
    GameDefinition<TableState<D>, TableAction, TableView>,
    Redraws<TableState<D>> {
    /** The data with another card; null where the game has none to trade at this step. */
    protected open fun swap(state: TableState<D>, context: ReduceContext): D? = null

    /** A step opened afresh around [data], for games that work something out from the card. */
    protected fun reopened(state: TableState<D>, data: D, context: ReduceContext): D =
        open(state.copy(data = data), context).data

    /** Only while nobody has answered or drawn yet. */
    override fun redraw(state: TableState<D>, context: ReduceContext): TableState<D>? {
        if (state.finished || state.inputs.isNotEmpty() || state.sheets.isNotEmpty()) return null
        return swap(state, context)?.let { state.copy(data = it) }
    }

    /** The game's data and number of rounds; zero rounds if no cards fit the party. */
    protected abstract fun deal(context: SetupContext): Pair<D, Int>

    /** Prepares a round: the step it starts with and what is new in the data. */
    protected abstract fun open(state: TableState<D>, context: ReduceContext): Opening<D>

    /** Who is asked for something in this step. */
    abstract fun expected(state: TableState<D>): Set<PlayerId>

    /** Everyone has answered, or the host closed the step. */
    protected abstract fun resolve(state: TableState<D>, context: ReduceContext): Transition<TableState<D>>

    /** The host moves on from a resting step: the next step of the round, or null to end the round. */
    protected open fun proceed(state: TableState<D>, context: ReduceContext): Transition<TableState<D>>? = null

    /** What [viewer] (null: the shared screen) sees; the common fields are filled in by the caller. */
    protected abstract fun render(state: TableState<D>, viewer: PlayerId?): TableView

    /** Set when [player] may step in although nobody is waiting for them. */
    protected open fun interjects(state: TableState<D>, player: PlayerId): Boolean = false

    /** A reply that does not fit the step is ignored. */
    protected open fun accepts(state: TableState<D>, player: PlayerId, values: List<String>): Boolean =
        values.isNotEmpty()

    /** Set in the steps where [player] draws; the reply "done" then hands the sheet in. */
    protected open fun pen(state: TableState<D>, player: PlayerId): Pen? = null

    /** Stores the reply and resolves the step once the last one is in. */
    protected open fun receive(
        state: TableState<D>,
        send: TableAction.Send,
        context: ReduceContext,
    ): Transition<TableState<D>> {
        val allowed = send.player in expected(state) && send.player !in state.inputs
        val drawing = send.values.firstOrNull() == LINE || send.values.firstOrNull() == UNDO
        return when {
            allowed && drawing -> draw(state, send)
            allowed && accepts(state, send.player, send.values) -> store(state, send, context)
            else -> Transition(state)
        }
    }

    private fun store(state: TableState<D>, send: TableAction.Send, context: ReduceContext): Transition<TableState<D>> {
        val at = if (send.at > 0) minOf(send.at, context.now) else context.now
        val updated = state.copy(
            inputs = state.inputs + (send.player to send.values),
            times = state.times + (send.player to at),
        )
        return if (updated.inputs.keys.containsAll(expected(updated))) settle(updated, context) else Transition(updated)
    }

    private fun draw(state: TableState<D>, send: TableAction.Send): Transition<TableState<D>> {
        val pen = pen(state, send.player) ?: return Transition(state)
        val sheet = state.sheets[send.player].orEmpty().drawn(send.values, pen)
        return Transition(state.copy(sheets = state.sheets + (send.player to sheet)))
    }

    private fun settle(state: TableState<D>, context: ReduceContext) =
        resolve(state, context).let { Transition(fresh(state, it.state), it.effects) }

    /** A new step starts with an empty table. */
    private fun fresh(before: TableState<D>, after: TableState<D>) =
        if (before.step == after.step) after else after.cleared()

    private fun TableState<D>.cleared() = copy(inputs = emptyMap(), times = emptyMap(), sheets = emptyMap())

    private fun round(state: TableState<D>, context: ReduceContext): TableState<D> {
        val opening = open(state, context)
        return state.copy(data = opening.data, step = opening.step).cleared()
    }

    override fun setup(context: SetupContext): TableState<D> {
        val (data, rounds) = deal(context)
        val state = TableState(
            context.players,
            data,
            step = "",
            totalRounds = rounds,
            finished = rounds == 0,
            typed = profileAnswers(context),
        )
        return if (state.finished) state else round(state, ReduceContext(context.random, context.now))
    }

    override fun reduce(state: TableState<D>, action: TableAction, context: ReduceContext): Transition<TableState<D>> {
        if (state.finished) return Transition(state)
        return when (action) {
            is TableAction.Send -> noting(typedIn(state, action), receive(state, action, context))
            TableAction.Close -> if (expected(state).isEmpty()) Transition(state) else settle(state, context)
            TableAction.Next -> next(state, context)
            TableAction.End -> Transition(state.copy(finished = true))
        }
    }

    /** The typed profile cards count as written by their owners. */
    private fun profileAnswers(context: SetupContext): Map<String, Language> = context.players.flatMap { player ->
        context.facts[player.id].orEmpty().values.map { it.trim() to player.language }
    }.toMap()

    /** The texts of a reply to a writing task; nothing for any other reply. */
    private fun typedIn(state: TableState<D>, send: TableAction.Send): Map<String, Language> {
        val asked = send.player in expected(state) && send.player !in state.inputs
        if (!asked || render(state, send.player).task !is Task.Write) return emptyMap()
        val language = state.players.first { it.id == send.player }.language
        return send.values.map { it.trim() }.filter { it.isNotEmpty() }.associateWith { language }
    }

    private fun noting(typed: Map<String, Language>, transition: Transition<TableState<D>>) = if (typed.isEmpty()) {
        transition
    } else {
        Transition(transition.state.copy(typed = transition.state.typed + typed), transition.effects)
    }

    private fun next(state: TableState<D>, context: ReduceContext): Transition<TableState<D>> {
        if (expected(state).isNotEmpty()) return Transition(state)
        val within = proceed(state, context)
        return when {
            within != null -> Transition(fresh(state, within.state), within.effects)
            state.round >= state.totalRounds -> Transition(state.copy(finished = true))
            else -> Transition(round(state.copy(round = state.round + 1), context))
        }
    }

    override fun publicView(state: TableState<D>) = view(state, null)

    override fun playerView(state: TableState<D>, player: PlayerId) = view(state, player)

    private fun view(state: TableState<D>, viewer: PlayerId?): TableView {
        val expected = if (state.finished) emptySet() else expected(state)
        // A finished game has nothing left to show but the scores, and may have run out of cards.
        val own = if (state.finished) table(state) else render(state, viewer)
        val asked = viewer != null && viewer in expected && viewer !in state.inputs
        val shown = own.copy(
            round = state.round,
            step = "${state.round}-${state.step}",
            task = own.task.takeIf { asked || (viewer != null && !state.finished && interjects(state, viewer)) },
            secret = if (viewer == null) emptyList() else own.secret,
            help = if (viewer == null) emptyList() else own.help,
            photos = if (viewer == null) own.photos else emptyList(),
            hand = when {
                viewer == null -> emptyList()
                asked -> own.hand
                else -> own.hand.map { it.copy(move = null) }
            },
            expected = expected,
            done = state.inputs.keys,
            scores = state.scores,
            teamScore = state.teamScore,
            finished = state.finished,
        )
        // Looked for only after the secrets of others are gone.
        return shown.copy(typed = (own.typed + shown.typedAmong(state.typed)).distinct())
    }

    /** The starting point of [render]. */
    protected fun table(state: TableState<D>, title: LocalizedText? = null, info: LocalizedText? = null) =
        TableView(state.players, state.round, state.totalRounds, state.step, title, info)
}
