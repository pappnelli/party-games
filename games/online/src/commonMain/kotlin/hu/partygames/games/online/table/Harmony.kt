package hu.partygames.games.online.table

import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId

private const val HIGHEST = 100
private const val DEFAULT_LEVELS = 8
private const val STARS = 1

data class HarmonyData(
    val levels: Int,
    val hands: Map<PlayerId, List<Int>> = emptyMap(),
    /** The cards put down on this level, in the order they came. */
    val pile: List<Int> = emptyList(),
    val lives: Int,
    val stars: Int = STARS,
    /** Who has asked for the star. */
    val asking: Set<PlayerId> = emptySet(),
    /** Cards lost to the last mistake. */
    val missed: List<Int> = emptyList(),
    val moves: Int = 0,
)

/**
 * "In tune": everyone holds secret numbers and the team puts them down in rising order without a word.
 * A level has as many cards per player as its number. Steps "play:N" and "done:N".
 */
@Suppress("TooManyFunctions") // One function per hook of the template.
class Harmony : TableGame<HarmonyData>() {
    override val meta = meta("harmony", 2, 10)
    override val rules = schema(RuleSetting.Choice(TableRules.ROUNDS, listOf(5, 8, 10), DEFAULT_LEVELS))

    override fun deal(context: SetupContext): Pair<HarmonyData, Int> {
        // No level may need more cards than the deck holds.
        val levels = minOf(context.rules.number(TableRules.ROUNDS), HIGHEST / context.players.size)
        return HarmonyData(levels, lives = context.players.size.coerceAtMost(MAX_LIVES)) to levels
    }

    override fun open(state: TableState<HarmonyData>, context: ReduceContext): Opening<HarmonyData> {
        val deck = (1..HIGHEST).shuffled(context.random)
        val hands = state.ids.mapIndexed { seat, player ->
            player to deck.drop(seat * state.round).take(state.round).sorted()
        }.toMap()
        val data = state.data.copy(hands = hands, pile = emptyList(), asking = emptySet(), missed = emptyList())
        return Opening(data, "play:${data.moves}")
    }

    private fun playing(state: TableState<HarmonyData>) = state.step.startsWith("play")

    private fun holders(data: HarmonyData) = data.hands.filterValues { it.isNotEmpty() }.keys

    override fun expected(state: TableState<HarmonyData>): Set<PlayerId> =
        if (playing(state)) holders(state.data) else emptySet()

    override fun accepts(state: TableState<HarmonyData>, player: PlayerId, values: List<String>): Boolean =
        values.choice(2) != null

    /** Nothing waits for the others: a card counts the moment it is put down. */
    override fun receive(
        state: TableState<HarmonyData>,
        send: TableAction.Send,
        context: ReduceContext,
    ): Transition<TableState<HarmonyData>> {
        val choice = send.values.choice(2)
        if (send.player !in expected(state) || choice == null) return Transition(state)
        return if (choice == 0) play(state, send.player) else askStar(state, send.player)
    }

    /** The host closing the step puts down the lowest card of all. */
    override fun resolve(state: TableState<HarmonyData>, context: ReduceContext): Transition<TableState<HarmonyData>> =
        play(state, holders(state.data).minBy { state.data.hands.getValue(it).first() })

    private fun play(state: TableState<HarmonyData>, player: PlayerId): Transition<TableState<HarmonyData>> {
        val data = state.data
        val card = data.hands.getValue(player).first()
        val missed = data.hands.values.flatten().filter { it < card }.sorted()
        val hands = data.hands.mapValues { (who, held) ->
            held.filter { it > card || (who != player && it == card) }
        }
        val next = data.copy(
            hands = hands,
            pile = data.pile + missed + card,
            lives = data.lives - if (missed.isEmpty()) 0 else 1,
            missed = missed,
            asking = emptySet(),
        )
        return advance(state, next, if (missed.isEmpty()) emptyList() else penalties(state.ids, 1))
    }

    private fun askStar(state: TableState<HarmonyData>, player: PlayerId): Transition<TableState<HarmonyData>> {
        val data = state.data
        val asking = data.asking + player
        return when {
            data.stars == 0 -> Transition(state)
            asking.containsAll(holders(data)) -> useStar(state)
            else -> Transition(state.copy(data = data.copy(asking = asking)))
        }
    }

    private fun useStar(state: TableState<HarmonyData>): Transition<TableState<HarmonyData>> {
        val data = state.data
        // Everybody agreed: each shows their lowest card and puts it aside.
        val lowest = data.hands.values.mapNotNull { it.firstOrNull() }.sorted()
        val next = data.copy(
            hands = data.hands.mapValues { it.value.drop(1) },
            pile = data.pile + lowest,
            stars = data.stars - 1,
            asking = emptySet(),
            missed = emptyList(),
        )
        return advance(state, next, emptyList())
    }

    private fun advance(
        state: TableState<HarmonyData>,
        data: HarmonyData,
        effects: List<hu.partygames.core.engine.Effect>,
    ): Transition<TableState<HarmonyData>> {
        val moved = data.copy(moves = data.moves + 1)
        val over = moved.lives == 0
        val cleared = holders(moved).isEmpty()
        val step = if (over || cleared) "done:${moved.moves}" else "play:${moved.moves}"
        val score = if (cleared && !over) state.round else state.round - 1
        return state.copy(data = moved, step = step, inputs = emptyMap(), teamScore = score).becomes(effects)
    }

    override fun proceed(state: TableState<HarmonyData>, context: ReduceContext) =
        if (state.data.lives == 0) state.copy(finished = true).becomes() else null

    private fun status(state: TableState<HarmonyData>) = state.data.let { data ->
        val cards = state.ids.joinToString { "${state.name(it)}: ${data.hands[it].orEmpty().size}" }
        text(
            "Élet: ${data.lives} · Csillag: ${data.stars}\nKézben: $cards",
            "Lives: ${data.lives} · Stars: ${data.stars}\nIn hand: $cards",
        )
    }

    override fun render(state: TableState<HarmonyData>, viewer: PlayerId?): TableView {
        val data = state.data
        val hand = viewer?.let { data.hands[it] }.orEmpty()
        val top = data.pile.lastOrNull()?.toString() ?: "—"
        val view = table(state, title = same(top)).copy(
            status = status(state),
            secret = if (hand.isEmpty()) emptyList() else listOf(same(hand.joinToString("  "))),
            board = if (data.missed.isEmpty()) {
                emptyList()
            } else {
                val lost = data.missed.joinToString()
                listOf(Line(text("Kimaradt: $lost. Egy élet oda!", "Missed: $lost. A life is gone!"), strong = true))
            },
        )
        if (!playing(state)) {
            val won = data.lives > 0
            return view.copy(
                info = if (won) {
                    text("${state.round}. szint kész!", "Level ${state.round} cleared!")
                } else {
                    text("Elfogyott az élet.", "No lives left.")
                },
            )
        }
        val star = if (viewer in data.asking) {
            text("Csillagot kértél, várunk a többiekre", "Star asked, waiting for the others")
        } else {
            val count = data.asking.size
            text("Csillagot kérek ($count kéri)", "I ask for a star ($count asking)")
        }
        val task = hand.firstOrNull()?.let { card ->
            Task.Pick(
                listOfNotNull(text("Leteszem: $card", "Put down $card"), if (data.stars > 0) star else null),
            )
        }
        return view.copy(
            info = text("Szó nélkül, növekvő sorrendben! Saját telefon kell.", "In rising order, without a word!"),
            task = task,
        )
    }

    private companion object {
        const val MAX_LIVES = 5
    }
}
