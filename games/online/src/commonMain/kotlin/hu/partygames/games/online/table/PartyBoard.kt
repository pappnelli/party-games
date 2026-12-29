package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Heat
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.Effect
import hu.partygames.core.engine.GameDefinition
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId

private const val DIE = 6
private const val PRIZE_STEPS = 2
private const val WIN_POINTS = 3

/** About how many cards a player draws; only for spreading the levels over the game. */
private const val DARES_EACH = 3

object BoardRules {
    const val LENGTH = "size"
    const val GAMES = "games"

    /** A board of the group's own, see [BoardCode]. */
    const val BOARD = "board"
}

enum class BoardPhase { ROLL, GIVE, DARE, MINI_NEXT, MINI, WON }

data class BoardState(
    val context: SetupContext,
    /** The squares between start (place 0) and finish. */
    val fields: List<Field>,
    val places: Map<PlayerId, Int>,
    val dares: List<Card>,
    val useGames: Boolean,
    val current: PlayerId,
    val phase: BoardPhase = BoardPhase.ROLL,
    /** What has happened since the last roll was asked for. */
    val news: List<LocalizedText> = emptyList(),
    val dare: LocalizedText? = null,
    val skipping: Set<PlayerId> = emptySet(),
    val next: MiniGame? = null,
    val mini: MiniRun? = null,
    val scores: Map<PlayerId, Int> = emptyMap(),
    val moves: Int = 0,
    val die: Die? = null,
    val finished: Boolean = false,
) {
    val players: List<Player> get() = context.players
    val finish: Int get() = fields.size + 1

    fun name(id: PlayerId): String = players.first { it.id == id }.name
    fun place(id: PlayerId): Int = places[id] ?: 0
    fun field(place: Int): Field? = fields.getOrNull(place - 1)
}

/**
 * Drinkopoly-like board game that ties the app together: roll, do what the square says, and some squares
 * start a round of another game whose winners move ahead.
 */
@Suppress("TooManyFunctions") // The turn, the squares and the mini games are one state machine.
class PartyBoard(private val cards: List<Card>, private val minis: List<MiniGame>) :
    GameDefinition<BoardState, TableAction, TableView> {
    override val meta = meta("party-board", 2, 12)
    override val rules = schema(
        RuleSetting.Choice(BoardRules.LENGTH, listOf(20, 30, 40), 30),
        RuleSetting.Toggle(BoardRules.GAMES, true),
        Heat.setting,
        RuleSetting.Choice(BoardRules.BOARD, listOf(0), 0, allowsText = true),
    )

    override fun setup(context: SetupContext): BoardState {
        val own = context.rules.text(BoardRules.BOARD)?.let(BoardCode::decode).orEmpty()
        return BoardState(
            context = context,
            fields = own.ifEmpty { presetBoard(context.rules.number(BoardRules.LENGTH), context.random) },
            places = context.players.associate { it.id to 0 },
            dares = cards.dealt(context, DARES_EACH * context.players.size),
            useGames = context.rules.flag(BoardRules.GAMES),
            current = context.players.first().id,
        )
    }

    private fun expected(state: BoardState): Set<PlayerId> = when (state.phase) {
        BoardPhase.ROLL, BoardPhase.GIVE, BoardPhase.DARE -> setOf(state.current)
        BoardPhase.MINI -> state.mini!!.expected
        BoardPhase.MINI_NEXT, BoardPhase.WON -> emptySet()
    }

    override fun reduce(state: BoardState, action: TableAction, context: ReduceContext): Transition<BoardState> = when {
        state.finished -> Transition(state)
        action == TableAction.End -> Transition(state.copy(finished = true))
        state.phase == BoardPhase.MINI -> mini(state, action, context)
        action == TableAction.Next -> next(state, context)
        else -> answer(state, action, context)
    }

    /** A button of the current player, or the host deciding for somebody who is away. */
    private fun answer(state: BoardState, action: TableAction, context: ReduceContext): Transition<BoardState> {
        val count = choices(state).size
        val choice = when {
            count == 0 -> null
            action == TableAction.Close -> context.random.nextInt(count)
            action is TableAction.Send && action.player == state.current -> action.values.choice(count)
            else -> null
        } ?: return Transition(state)
        return when (state.phase) {
            BoardPhase.ROLL -> roll(state, context)
            BoardPhase.GIVE -> give(state, choice)
            else -> dared(state, drank = choice == 1)
        }
    }

    private fun next(state: BoardState, context: ReduceContext): Transition<BoardState> = when (state.phase) {
        BoardPhase.MINI_NEXT -> startMini(state, context)
        BoardPhase.WON -> Transition(state.copy(finished = true))
        else -> Transition(state)
    }

    private fun roll(state: BoardState, context: ReduceContext): Transition<BoardState> {
        val die = context.random.nextInt(1, DIE + 1)
        val player = state.current
        val name = state.name(player)
        val place = minOf(state.place(player) + die, state.finish)
        val moved = state.copy(
            places = state.places + (player to place),
            die = Die(die, (state.die?.number ?: 0) + 1),
            news = listOf(text("$name dobása: $die.", "$name rolled $die.")),
        )
        val field = moved.field(place)
        return if (field == null) {
            Transition(moved.turned(BoardPhase.WON).copy(scores = moved.scores + (player to WIN_POINTS)))
        } else {
            land(moved, field, context)
        }
    }

    private fun land(state: BoardState, field: Field, context: ReduceContext): Transition<BoardState> {
        val player = state.current
        val told = state.told(describe(field))
        return when (field.kind) {
            FieldKind.REST -> endTurn(told)

            FieldKind.DRINK -> endTurn(told, penalties(listOf(player), field.amount))

            FieldKind.ALL -> endTurn(told, penalties(state.players.map { it.id }, 1))

            FieldKind.FORWARD -> endTurn(told.shifted(player, field.amount))

            FieldKind.BACK -> endTurn(told.shifted(player, -field.amount))

            FieldKind.SKIP -> endTurn(told.copy(skipping = told.skipping + player))

            FieldKind.AGAIN -> Transition(told.turned(BoardPhase.ROLL))

            FieldKind.GIVE -> Transition(told.turned(BoardPhase.GIVE))

            FieldKind.TASK -> Transition(
                told.turned(BoardPhase.DARE).copy(
                    dare = same(
                        field.words.ifBlank {
                            field.kind.title.hu
                        },
                    ),
                ),
            )

            FieldKind.CARD -> card(told)

            FieldKind.GAME -> offerMini(told, context)
        }
    }

    private fun card(state: BoardState): Transition<BoardState> {
        val dare = state.dares.firstOrNull() ?: return endTurn(state)
        val rest = state.dares.drop(1) + dare
        return Transition(state.turned(BoardPhase.DARE).copy(dare = dare.text, dares = rest))
    }

    private fun offerMini(state: BoardState, context: ReduceContext): Transition<BoardState> {
        val fitting = if (state.useGames) minis.filter { it.fits(state.players.size) } else emptyList()
        return if (fitting.isEmpty()) {
            card(state)
        } else {
            Transition(state.turned(BoardPhase.MINI_NEXT).copy(next = fitting.random(context.random)))
        }
    }

    private fun startMini(state: BoardState, context: ReduceContext): Transition<BoardState> {
        // Whoever stepped on the square goes first in the game too.
        val first = state.players.indexOfFirst { it.id == state.current }
        val seats = state.players.drop(first) + state.players.take(first)
        val mini = state.next!!.start(state.context.copy(players = seats, random = context.random, now = context.now))
        return if (mini == null) card(state) else Transition(state.turned(BoardPhase.MINI).copy(mini = mini))
    }

    private fun mini(state: BoardState, action: TableAction, context: ReduceContext): Transition<BoardState> {
        val (mini, effects) = state.mini!!.reduce(action, context)
        if (!mini.over) return Transition(state.copy(mini = mini), effects)
        val best = mini.scores.values.maxOrNull() ?: 0
        val winners = mini.scores.filterValues { it == best && best > 0 }.keys
        val names = winners.joinToString { state.name(it) }
        val news = if (winners.isEmpty()) {
            text("A mini-játék döntetlen.", "Nobody won the mini game.")
        } else {
            text("$names $PRIZE_STEPS mezőt előrelép.", "$names move $PRIZE_STEPS squares ahead.")
        }
        val prized = winners.fold(state.copy(mini = null, news = listOf(news))) { board, winner ->
            board.shifted(winner, PRIZE_STEPS)
        }
        return endTurn(prized, effects)
    }

    private fun give(state: BoardState, choice: Int): Transition<BoardState> {
        val to = others(state)[choice]
        val amount = state.field(state.place(state.current))?.amount ?: 1
        val name = state.name(to)
        return endTurn(
            state.told(text("$name iszik: $amount", "$name drinks $amount")),
            penalties(listOf(to), amount),
        )
    }

    private fun dared(state: BoardState, drank: Boolean): Transition<BoardState> =
        endTurn(state.copy(dare = null), if (drank) penalties(listOf(state.current), 1) else emptyList())

    /** The next player who does not have to miss this turn. */
    private fun endTurn(state: BoardState, effects: List<Effect> = emptyList()): Transition<BoardState> {
        val ids = state.players.map { it.id }
        var skipping = state.skipping
        var news = state.news
        var player = ids.after(state.current)!!
        while (player in skipping) {
            skipping = skipping - player
            val name = state.name(player)
            news = news + text("$name kimarad.", "$name misses a turn.")
            player = ids.after(player)!!
        }
        val next = state.copy(current = player, skipping = skipping, news = news, dare = null, next = null)
        return Transition(next.turned(BoardPhase.ROLL), effects)
    }

    private fun BoardState.turned(phase: BoardPhase) = copy(phase = phase, moves = moves + 1)

    private fun BoardState.told(line: LocalizedText) = copy(news = news + line)

    /** Moves without doing what the new square says; only the dice can finish the race. */
    private fun BoardState.shifted(player: PlayerId, steps: Int) =
        copy(places = places + (player to (place(player) + steps).coerceIn(0, finish - 1)))

    private fun describe(field: Field): LocalizedText {
        val extra = if (field.kind.amount) ": ${field.amount}" else ""
        return text(
            "${field.kind.title.hu}$extra",
            "${field.kind.title.en}$extra",
        )
    }

    private fun others(state: BoardState) = state.players.map { it.id } - state.current

    private fun choices(state: BoardState): List<LocalizedText> = when (state.phase) {
        BoardPhase.ROLL -> listOf(text("Dobok", "Roll"))
        BoardPhase.GIVE -> others(state).map { same(state.name(it)) }
        BoardPhase.DARE -> listOf(text("Megcsináltam", "Done"), text("Inkább iszom", "I drink instead"))
        else -> emptyList()
    }

    override fun publicView(state: BoardState) = view(state, null)

    override fun playerView(state: BoardState, player: PlayerId) = view(state, player)

    private fun view(state: BoardState, viewer: PlayerId?): TableView {
        val mini = state.mini
        // Ended in the middle of a mini game, the board itself has the last word.
        return if (state.phase == BoardPhase.MINI && mini != null && !state.finished) {
            val inner = mini.view(viewer)
            inner.copy(
                round = 1,
                totalRounds = 1,
                step = "m${state.moves}-${inner.step}",
                finished = false,
            )
        } else {
            board(state)
        }
    }

    private fun board(state: BoardState): TableView {
        val name = state.name(state.current)
        val title = when (state.phase) {
            BoardPhase.ROLL -> text("$name dob", "$name rolls")

            BoardPhase.GIVE -> text("$name, ki igyon?", "$name, who drinks?")

            BoardPhase.DARE -> state.dare ?: same(name)

            BoardPhase.MINI_NEXT -> state.next!!.name.let {
                text("Mini-játék: ${it.hu}", "Mini game: ${it.en}")
            }

            else -> text("$name beért, nyert!", "$name reached the finish and wins!")
        }
        val news = state.news.takeIf { it.isNotEmpty() }?.let { lines ->
            text(lines.joinToString("\n") { it.hu }, lines.joinToString("\n") { it.en })
        }
        return TableView(
            players = state.players,
            round = 1,
            totalRounds = 1,
            step = "board-${state.moves}",
            title = title,
            info = news,
            status = standings(state),
            choices = choices(state),
            track = track(state),
            die = state.die,
            expected = if (state.finished) emptySet() else expected(state),
            scores = state.scores,
            finished = state.finished,
        )
    }

    private fun standings(state: BoardState): LocalizedText = same(
        state.players.joinToString("   ") { "${it.name} ${state.place(it.id)}/${state.finish}" },
    )

    private fun track(state: BoardState): List<Square> = (0..state.finish).map { place ->
        val icon = when (place) {
            0 -> "flag-checkered"
            state.finish -> "trophy"
            else -> state.field(place)!!.kind.icon
        }
        val here = state.players.indices.filter { state.place(state.players[it].id) == place }
        Square(
            icon = icon,
            pawns = here.joinToString("") { state.players[it].name.take(1) },
            current = here.any { state.players[it].id == state.current },
            who = here,
        )
    }
}
