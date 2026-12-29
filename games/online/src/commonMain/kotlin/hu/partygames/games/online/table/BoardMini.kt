package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.Effect
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.model.PlayerId

/** One round of another game, played in the middle of the board game. */
interface MiniRun {
    val expected: Set<PlayerId>
    val scores: Map<PlayerId, Int>

    /** Its first round has ended. */
    val over: Boolean

    fun reduce(action: TableAction, context: ReduceContext): Pair<MiniRun, List<Effect>>

    fun view(viewer: PlayerId?): TableView
}

private class Mini<D : Any>(private val game: TableGame<D>, private val state: TableState<D>) : MiniRun {
    override val expected get() = game.expected(state)
    override val scores get() = state.scores
    override val over get() = state.finished || state.round > 1

    override fun reduce(action: TableAction, context: ReduceContext): Pair<MiniRun, List<Effect>> {
        val next = game.reduce(state, action, context)
        return Mini(game, next.state) to next.effects
    }

    override fun view(viewer: PlayerId?) =
        if (viewer == null) game.publicView(state) else game.playerView(state, viewer)
}

/** A game the board can start. [create] is only called when its square is hit. */
class MiniGame(val id: String, val name: LocalizedText, private val create: () -> TableGame<*>) {
    private val meta by lazy { create().meta }

    fun fits(players: Int) = players in meta.minPlayers..meta.maxPlayers

    /** Null if it has no cards for this party. */
    fun start(context: SetupContext): MiniRun? = run(create(), context)

    private fun <D : Any> run(game: TableGame<D>, context: SetupContext): MiniRun? {
        val rules = context.copy(rules = game.rules.resolve())
        return Mini(game, game.setup(rules)).takeUnless { it.over }
    }
}

/** The games a square of the board can start. */
fun miniGames(deck: (String) -> List<Card>): List<MiniGame> = listOf(
    MiniGame("fastest-hand", text("Csapj le!", "Slam It!")) { ReflexNet() },
    MiniGame("quiz", text("Bulikvíz", "Party Quiz")) { Quiz(deck("quiz")) },
    MiniGame("frequency", text("Hol a skálán?", "Where on the Scale?")) { DialNet(deck("frequency")) },
    MiniGame("shades", text("Találd el a színt!", "Find the Colour!")) { Shades() },
    MiniGame("just-one", text("Egyetlen szó", "Just One Word")) { JustOne(deck("just-one")) },
    MiniGame("most-likely", text("Ki a legvalószínűbb?", "Most Likely To")) { MostLikelyNet(deck("most-likely")) },
    MiniGame("never-have-i-ever", text("Én még soha", "Never Have I Ever")) { NeverNet(deck("never-have-i-ever")) },
    MiniGame("would-you-rather", text("Ezt vagy azt?", "Would You Rather?")) {
        EitherNet(deck("would-you-rather"))
    },
    MiniGame("dark-humour", text("Fekete humor", "Dark Humour")) {
        DarkHumour(deck("dark-prompts"), deck("dark-answers"))
    },
    MiniGame("punchline", text("Poénpárbaj", "Punchline Duel")) { PunchlineMini(deck("punchline")) },
    MiniGame("bomb", text("Bomba", "Bomb")) { BombNet(deck("bomb")) },
    MiniGame("doodle-duel", text("Firkapárbaj", "Doodle Duel")) { DoodleDuel(deck("quick-sketch")) },
    MiniGame("quick-sketch", text("Gyorsfirka", "Quick Sketch")) { QuickSketchNet(deck("quick-sketch")) },
    MiniGame("fake-artist", text("Hamis művész", "Fake Artist")) { FakeArtistNet(deck("fake-artist")) },
)
