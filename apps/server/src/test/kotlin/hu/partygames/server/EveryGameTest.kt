package hu.partygames.server

import hu.partygames.core.engine.GameView
import hu.partygames.core.engine.LocalGameSession
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.core.net.NetGame
import hu.partygames.core.net.NetJson
import hu.partygames.games.online.PromptAction
import hu.partygames.games.online.PromptPhase
import hu.partygames.games.online.PromptView
import hu.partygames.games.online.onlineGames
import hu.partygames.games.online.table.BoardCode
import hu.partygames.games.online.table.BoardRules
import hu.partygames.games.online.table.Field
import hu.partygames.games.online.table.FieldKind
import hu.partygames.games.online.table.PartyBoard
import hu.partygames.games.online.table.TableAction
import hu.partygames.games.online.table.TableView
import hu.partygames.games.online.table.Task
import hu.partygames.games.online.table.actor
import hu.partygames.games.online.table.miniGames
import java.io.File
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val MAX_MOVES = 3000
private const val SEEDS = 12
private const val SQUARES = 6
private const val MINI_PLAYERS = 4

/** Robots play every game the server offers, with valid replies and with an impatient host. */
class EveryGameTest {
    private val games = onlineGames(::bundledDeck)

    private fun players(count: Int) = (0 until count).map {
        Player(PlayerId("p$it"), "Player$it", if (it % 2 == 0) Language.HU else Language.EN)
    }

    private val facts = (0 until 6).associate {
        PlayerId("p$it") to mapOf("food" to "food$it", "place" to "place$it", "job" to "job$it")
    }

    /** The end-to-end test on a phone starts the games from this list. */
    @Test
    fun theListForThePhoneIsComplete() {
        val listed = File("../../.maestro/online-games.txt").readLines().filter { it.isNotBlank() }
        assertEquals(games.map { it.definition.meta.id }, listed)
    }

    @Test
    fun everyGameCanBePlayedToTheEnd() {
        games.forEach { game ->
            val meta = game.definition.meta
            listOf(meta.minPlayers, meta.maxPlayers).forEach { count ->
                repeat(SEEDS) { seed -> play(game, count, seed, impatient = seed % 3 == 0) }
            }
        }
    }

    /** A board of nothing but mini game squares, once for each mini game, so that none is left to chance. */
    @Test
    fun everyMiniGameOfTheBoardCanBePlayed() {
        val squares = BoardCode.encode(List(SQUARES) { Field(FieldKind.GAME) })
        miniGames(::bundledDeck).forEach { mini ->
            val board = PartyBoard(bundledDeck("board"), listOf(mini))
            val game = NetGame(board, TableAction.serializer(), TableView.serializer()) { it.actor }
            repeat(SEEDS) { seed ->
                play(game, MINI_PLAYERS, seed, impatient = seed % 3 == 0, texts = mapOf(BoardRules.BOARD to squares))
            }
        }
    }

    private fun <S : Any, A : Any, V : GameView> play(
        game: NetGame<S, A, V>,
        count: Int,
        seed: Int,
        impatient: Boolean,
        texts: Map<String, String> = emptyMap(),
    ) {
        var time = 1000L
        val session = LocalGameSession(
            game.definition,
            players(count),
            PartyProfile(spice = 1, intimacy = 1),
            seed = seed.toLong(),
            clock = { time },
            facts = facts,
            ruleTexts = texts,
        )
        val label = "${game.id} with $count players, seed $seed"
        assertTrue(!session.view.value.finished, "$label did not start")
        val random = Random(seed)
        var moves = 0
        while (!session.view.value.finished) {
            assertTrue(moves++ < MAX_MOVES, "$label never ends")
            time += 500
            // Everything a client gets must survive the trip.
            val shared = NetJson.encodeToString(game.views, session.view.value)
            NetJson.decodeFromString(game.views, shared)
            @Suppress("UNCHECKED_CAST")
            val actions = moves(session.view.value, { session.viewFor(it) }, random, time, impatient) as List<A>
            actions.forEach { session.send(it) }
        }
        assertEquals(count, session.view.value.players.size)
    }

    private fun moves(
        view: GameView,
        viewFor: (PlayerId) -> GameView,
        random: Random,
        now: Long,
        impatient: Boolean,
    ): List<Any> = when (view) {
        is TableView -> table(view, viewFor, random, now, impatient)
        is PromptView -> prompt(view, viewFor, random, impatient)
        else -> error("unknown view")
    }

    private fun table(
        view: TableView,
        viewFor: (PlayerId) -> GameView,
        random: Random,
        now: Long,
        impatient: Boolean,
    ): List<TableAction> {
        assertTrue(view.secret.isEmpty() && view.task == null, "the shared screen shows something private")
        if (view.resting || view.choices.isNotEmpty()) return listOf(hostMove(view, random, now))
        val replies = view.expected.flatMap { player ->
            val own = viewFor(player) as TableView
            val task = own.task ?: return@flatMap emptyList()
            // A drawing is a line or two, then handing the sheet in.
            val sent = if (task is Task.Draw) {
                listOf(listOf("line", "10 10 500 500", "new", "1"), listOf("line", "600 600", "more"), listOf("done"))
            } else {
                listOfNotNull(if (task is Task.Play) listOf(play(own, task, random)) else reply(task, random))
            }
            sent.map { TableAction.Send(player, it, at = now) }
        }
        // Closing a card turn early means a forced draw, so there it is rarer.
        val cards = view.expected.any { (viewFor(it) as TableView).task is Task.Play }
        val closes = replies.isEmpty() || (impatient && random.nextInt(if (cards) 12 else 3) == 0)
        // The impatient host sometimes cuts a step short after a few replies.
        return if (closes) replies.take(1) + TableAction.Close else replies
    }

    /** The next step, or somebody tapping in a result on the screen. */
    private fun hostMove(view: TableView, random: Random, now: Long) = if (view.resting) {
        TableAction.Next
    } else {
        TableAction.Send(view.expected.random(random), listOf("${random.nextInt(view.choices.size)}"), at = now)
    }

    /**
     * A card whenever there is one, as people do: somebody who keeps drawing never gets rid of the hand.
     * Of several buttons the last one (in Makao the call) is pressed now and then.
     */
    private fun play(view: TableView, task: Task.Play, random: Random): String {
        val cards = view.hand.mapNotNull { it.move }
        val buttons = task.actions.indices.map { "a$it" }
        return when {
            cards.isEmpty() -> buttons.random(random)
            buttons.size > 1 && random.nextInt(3) == 0 -> buttons.last()
            else -> cards.random(random)
        }
    }

    private fun reply(task: Task, random: Random): List<String>? = when (task) {
        is Task.Write -> task.fields.map { listOf("alma", "banán", "citrom", "dió")[random.nextInt(4)] }

        is Task.Pick -> if (task.options.isEmpty()) {
            emptyList()
        } else {
            task.options.indices.shuffled(random).take(maxOf(1, task.count)).map { "$it" }
        }

        is Task.Rate -> listOf("${random.nextInt(task.min, task.max + 1)}")

        is Task.Colour -> listOf("${random.nextInt(task.grid.columns * task.grid.rows)}")

        is Task.Buzz -> listOf("buzz")

        is Task.Draw, is Task.Play -> null

        // Enough of a JPEG for the server, which never opens it.
        is Task.Photo -> List(task.count) { "/9j/4AAQSkZJRg" }

        is Task.Bingo -> if (task.requests.isNotEmpty()) {
            listOf("answer", "0", "yes")
        } else {
            val free = task.cells.indices.filter { task.cells[it].signedBy == null && task.cells[it].asked == null }
            free.randomOrNull(random)?.let { listOf("cell", "$it", "${random.nextInt(task.people.size)}") }
        }
    }

    private fun prompt(
        view: PromptView,
        viewFor: (PlayerId) -> GameView,
        random: Random,
        impatient: Boolean,
    ): List<PromptAction> = when (view.phase) {
        PromptPhase.WRITE -> view.players.filter { it.id != view.about }
            .map { PromptAction.Answer(it.id, "answer ${random.nextInt(4)}") } +
            if (impatient) listOf(PromptAction.Close) else emptyList()

        PromptPhase.VOTE -> view.voters.mapNotNull { voter ->
            val options = (viewFor(voter) as PromptView).options
            options.indices.filter { !options[it].mine }.randomOrNull(random)?.let { PromptAction.Vote(voter, it) }
        } + PromptAction.Close

        PromptPhase.REVEAL -> listOf(PromptAction.Next)
    }
}
