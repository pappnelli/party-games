package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Grade
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId
import hu.partygames.games.quick.Bomb
import hu.partygames.games.quick.BombRules

/** The reply of the holder's screen when the fuse it was told about has burnt down. */
const val BOOM = "boom"

private const val HAND_ON = "0"
private const val BOOM_SIPS = 3
private const val SECOND = 1000L

data class BombNetData(
    val deck: List<Card>,
    val fuse: Int,
    val holder: Int = 0,
    /** When the lit bomb goes off, on the server's clock. */
    val explodeAt: Long = 0,
    val passes: Int = 0,
)

/**
 * The bomb on everybody's own phone: the holder says a word aloud and passes it on before the hidden fuse
 * burns down. Steps: "ready", "tick N", "boom". Everyone who was not holding it scores.
 */
@Suppress("TooManyFunctions") // One function per hook of the template.
class BombNet(private val cards: List<Card>) : TableGame<BombNetData>() {
    override val meta = meta("bomb", 2)
    override fun swap(state: TableState<BombNetData>, context: ReduceContext): BombNetData? {
        val cards = state.data.deck.swapped(state.round)?.takeIf { state.step == "ready" } ?: return null
        return state.data.copy(deck = cards)
    }
    override val rules = schema(
        rounds(1, 3, 6, 10, default = 3),
        RuleSetting.Choice(BombRules.MODE, listOf(BombRules.CATEGORY, BombRules.SYLLABLE), BombRules.CATEGORY),
        RuleSetting.Choice(BombRules.FUSE, listOf(0, 1, 2), default = 1),
        Grade.setting,
    )

    override fun deal(context: SetupContext): Pair<BombNetData, Int> {
        val syllables = context.rules.number(BombRules.MODE) == BombRules.SYLLABLE
        val tag = if (syllables) "syllable" else "category"
        val deck = cards.filter { tag in it.tags }.dealt(context, context.rules.number(TableRules.ROUNDS))
        val rounds = if (deck.isEmpty()) 0 else context.rules.number(TableRules.ROUNDS)
        return BombNetData(deck, context.rules.number(BombRules.FUSE)) to rounds
    }

    override fun open(state: TableState<BombNetData>, context: ReduceContext): Opening<BombNetData> {
        val starter = (state.round - 1) % state.players.size
        return Opening(state.data.copy(holder = starter, explodeAt = 0, passes = 0), "ready")
    }

    private fun holder(state: TableState<BombNetData>) = state.players[state.data.holder % state.players.size]

    override fun expected(state: TableState<BombNetData>): Set<PlayerId> =
        if (state.step == "boom") emptySet() else setOf(holder(state).id)

    override fun accepts(state: TableState<BombNetData>, player: PlayerId, values: List<String>): Boolean =
        values == listOf(HAND_ON) || (values == listOf(BOOM) && state.step != "ready")

    override fun resolve(state: TableState<BombNetData>, context: ReduceContext): Transition<TableState<BombNetData>> {
        val data = state.data
        return when {
            state.step == "ready" -> {
                val seconds = Bomb.FUSE_SECONDS[data.fuse].random(context.random)
                val lit = data.copy(explodeAt = context.now + seconds * SECOND)
                state.copy(data = lit, step = "tick 0").becomes()
            }

            context.now >= data.explodeAt -> explode(state)

            // A screen with a fast clock: nothing happens, and the holder is still asked.
            state.inputs.values.any { it == listOf(BOOM) } -> state.copy(inputs = emptyMap()).becomes()

            else -> {
                val next = data.copy(holder = (data.holder + 1) % state.players.size, passes = data.passes + 1)
                state.copy(data = next, step = "tick ${next.passes}").becomes()
            }
        }
    }

    private fun explode(state: TableState<BombNetData>): Transition<TableState<BombNetData>> {
        val loser = holder(state).id
        return state.copy(step = "boom")
            .plus((state.ids - loser).associateWith { 1 })
            .becomes(penalties(listOf(loser), BOOM_SIPS))
    }

    override fun render(state: TableState<BombNetData>, viewer: PlayerId?): TableView {
        val name = holder(state).name
        val card = state.data.deck.of(state.round).text
        return when (state.step) {
            "boom" -> table(state, title = text("BUMM! $name kezében robbant!", "BOOM! $name was holding it!"))
                .copy(info = card)

            "ready" -> table(state, title = card, info = text("$name kezd.", "$name starts.")).copy(
                task = viewer?.let { Task.Pick(listOf(text("Meggyújtom", "Light the fuse"))) },
                direct = true,
            )

            else -> table(state, title = card, info = text("A bomba $name kezében van!", "$name has the bomb!")).copy(
                task = viewer?.let { Task.Pick(listOf(text("Mondtam, passzolom!", "Said it, pass it on!"))) },
                direct = true,
                fuseAt = state.data.explodeAt.takeIf { viewer == holder(state).id },
            )
        }
    }
}
