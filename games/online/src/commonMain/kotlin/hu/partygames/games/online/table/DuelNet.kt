package hu.partygames.games.online.table

import hu.partygames.core.engine.Effect
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.model.PlayerId

private const val HAND_DRAW = 2
private const val SUPPLY = 2
private const val SHIELD_CHANCE = 2

/** The button that is not a card: end the turn, take the hit. */
internal const val PASS = "a0"

/**
 * Párbaj: a card fight with hidden sides. Steps "turn:N" (play cards), "target:N" (whom), "parry:N",
 * "brawl:N", "duel:N", "discard:N" and "over:N". The whole game is one round.
 */
@Suppress("TooManyFunctions") // One function per hook of the template and per step.
class DuelNet : TableGame<DuelData>() {
    override val meta = meta("duel", 4, 8)
    override val rules = schema()

    override fun deal(context: SetupContext): Pair<DuelData, Int> {
        val roles = duelRoles(context.players.size).shuffled(context.random)
        val heroes = DuelHero.entries.shuffled(context.random)
        val fighters = context.players.mapIndexed { index, player ->
            val fighter = Fighter(roles[index], heroes[index], life = 1)
            player.id to fighter.copy(life = fighter.maxLife)
        }.toMap()
        val captain = fighters.entries.first { it.value.role == DuelRole.CAPTAIN }.key
        val names = context.players.associate { it.id to it.name }
        return DuelData(fighters, names, current = captain) to 1
    }

    override fun open(state: TableState<DuelData>, context: ReduceContext): Opening<DuelData> {
        var data = state.data.copy(deck = duelDeck().shuffled(context.random))
        data.order.forEach { data = data.draw(it, data.of(it).maxLife, context.random) }
        return Opening(begin(data, data.current, context), "turn:${data.moves}")
    }

    private fun begin(data: DuelData, player: PlayerId, context: ReduceContext): DuelData {
        val count = HAND_DRAW + if (data.of(player).hero == DuelHero.QUICK) 1 else 0
        return data.copy(current = player, struck = false, play = null, duellist = null)
            .draw(player, count, context.random)
    }

    private fun TableState<DuelData>.kind() = step.substringBefore(':')

    private fun TableState<DuelData>.to(kind: String, next: DuelData) =
        copy(data = next.copy(moves = data.moves + 1), step = "$kind:${data.moves + 1}")

    override fun expected(state: TableState<DuelData>): Set<PlayerId> {
        val data = state.data
        return when (state.kind()) {
            "over" -> emptySet()
            "parry", "brawl" -> data.play?.targets.orEmpty().filter { data.alive(it) }.toSet()
            "duel" -> setOfNotNull(data.duellist)
            else -> setOf(data.current)
        }
    }

    override fun accepts(state: TableState<DuelData>, player: PlayerId, values: List<String>): Boolean {
        val data = state.data
        val reply = values.first()
        if (state.kind() == "target") return values.choice(data.targets().size + 1) != null
        val card = reply.move('c')?.let { data.of(player).hand.getOrNull(it) }
        return when {
            card != null -> data.playable(state.kind(), player, card)
            state.kind() == "discard" -> false
            else -> reply == PASS
        }
    }

    override fun resolve(state: TableState<DuelData>, context: ReduceContext): Transition<TableState<DuelData>> =
        when (state.kind()) {
            "target" -> aim(state, context)
            "parry", "brawl" -> defend(state, context)
            "duel" -> answer(state, context)
            "discard" -> throwAway(state, context)
            else -> turn(state, context)
        }

    /** The card a player sent in this step, if they sent one. */
    private fun TableState<DuelData>.sent(player: PlayerId): DuelCard? =
        inputs[player]?.first()?.move('c')?.let { data.of(player).hand.getOrNull(it) }

    private fun turn(state: TableState<DuelData>, context: ReduceContext): Transition<TableState<DuelData>> {
        val data = state.data
        val player = data.current
        val card = state.sent(player) ?: return endTurn(state, data, context)
        return when {
            card.kind.gear -> state.to("turn", data.equip(player, card)).becomes()

            card.kind in AIMED -> state.to("target", data.copy(play = Play(card, player))).becomes()

            card.kind == DuelKind.BRAWL -> {
                val others = data.order.filter { it != player && data.alive(it) }.toSet()
                val played = data.lose(player, card).copy(play = Play(card, player, others))
                state.to("brawl", played.announced(card)).becomes()
            }

            else -> state.to("turn", data.lose(player, card).announced(card).use(card.kind, player, context))
                .becomes()
        }
    }

    private fun DuelData.equip(player: PlayerId, card: DuelCard): DuelData {
        val old = of(player).gear.firstOrNull { it.kind == card.kind || (card.kind.reach > 0 && it.kind.reach > 0) }
        val cleared = old?.let { lose(player, it) } ?: this
        return cleared.with(player) { copy(hand = hand - card, gear = gear + card) }.announced(card)
    }

    private fun DuelData.announced(card: DuelCard) =
        told("${name(current)}: ${card.kind.label.hu}", "${name(current)}: ${card.kind.label.en}")

    private fun DuelData.use(kind: DuelKind, player: PlayerId, context: ReduceContext): DuelData = when (kind) {
        DuelKind.DRINK -> heal(player, if (of(player).hero == DuelHero.MEDIC) 2 else 1)
        DuelKind.SUPPLIES -> draw(player, SUPPLY, context.random)
        else -> order.filter { alive(it) }.fold(this) { all, one -> all.heal(one, 1) }
    }

    private fun DuelData.heal(player: PlayerId, by: Int) = with(player) { copy(life = minOf(maxLife, life + by)) }

    private fun aim(state: TableState<DuelData>, context: ReduceContext): Transition<TableState<DuelData>> {
        val data = state.data
        val play = data.play!!
        val chosen = state.inputs[data.current]?.first()?.toIntOrNull()?.let { data.targets().getOrNull(it) }
            ?: return state.to("turn", data.copy(play = null)).becomes()
        val kind = play.card.kind
        val played = data.lose(data.current, play.card).told(
            "${data.name(data.current)}: ${kind.label.hu} → ${data.name(chosen)}",
            "${data.name(data.current)}: ${kind.label.en} → ${data.name(chosen)}",
        ).copy(play = play.copy(targets = setOf(chosen)))
        return when (kind) {
            DuelKind.STRIKE -> strike(state, played.copy(struck = true), chosen, context)
            DuelKind.CHALLENGE -> state.to("duel", played.copy(duellist = chosen)).becomes()
            else -> state.to("turn", played.take(kind, chosen, context).copy(play = null)).becomes()
        }
    }

    private fun strike(
        state: TableState<DuelData>,
        data: DuelData,
        target: PlayerId,
        context: ReduceContext,
    ): Transition<TableState<DuelData>> {
        val blocked = data.of(target).has(DuelKind.SHIELD) && context.random.nextInt(SHIELD_CHANCE) == 0
        if (!blocked) return state.to("parry", data).becomes()
        val told = data.told("${data.name(target)} pajzsa fogta a csapást.", "${data.name(target)}'s shield held.")
        return state.to("turn", told.copy(play = null)).becomes()
    }

    /** A pickpocket keeps one of the target's cards, a disarming throws one away: gear before hand. */
    private fun DuelData.take(kind: DuelKind, target: PlayerId, context: ReduceContext): DuelData {
        val fighter = of(target)
        val card = fighter.gear.ifEmpty { fighter.hand }.randomOrNull(context.random) ?: return this
        return if (kind == DuelKind.DISARM) {
            lose(target, card)
        } else {
            with(target) { copy(hand = hand - card, gear = gear - card) }.with(current) { copy(hand = hand + card) }
        }
    }

    /** Everyone aimed at either shows a parry or takes a wound. */
    private fun defend(state: TableState<DuelData>, context: ReduceContext): Transition<TableState<DuelData>> {
        var data = state.data
        val from = data.play!!.from
        val effects = mutableListOf<Effect>()
        expected(state).forEach { target ->
            val parry = state.sent(target)
            data = if (parry != null) {
                data.lose(target, parry)
            } else {
                val (hurt, drinks) = data.hurt(target, from, context.random)
                effects += drinks
                hurt
            }
        }
        return carryOn(state, data.copy(play = null), context, effects)
    }

    private fun answer(state: TableState<DuelData>, context: ReduceContext): Transition<TableState<DuelData>> {
        val data = state.data
        val duellist = data.duellist!!
        val other = if (duellist == data.current) data.play!!.targets.single() else data.current
        val strike = state.sent(duellist)
        if (strike != null) return state.to("duel", data.lose(duellist, strike).copy(duellist = other)).becomes()
        val (hurt, drinks) = data.hurt(duellist, other, context.random)
        return carryOn(state, hurt.copy(play = null, duellist = null), context, drinks)
    }

    /** After wounds: somebody may have won, or the player whose turn it was may be gone. */
    private fun carryOn(
        state: TableState<DuelData>,
        data: DuelData,
        context: ReduceContext,
        effects: List<Effect>,
    ): Transition<TableState<DuelData>> {
        val winners = data.fighters.winners()
        val points = data.order.filter { data.of(it).role in winners }.associateWith { 1 }
        return when {
            winners.isNotEmpty() -> state.to("over", data).plus(points).becomes(effects)
            data.alive(data.current) -> state.to("turn", data).becomes(effects)
            else -> Transition(passOn(state, data, context).state, effects)
        }
    }

    private fun endTurn(
        state: TableState<DuelData>,
        data: DuelData,
        context: ReduceContext,
    ): Transition<TableState<DuelData>> {
        val fighter = data.of(data.current)
        return if (fighter.hand.size > fighter.limit) {
            state.to("discard", data).becomes()
        } else {
            passOn(state, data, context)
        }
    }

    /** A card too many is thrown away one at a time; with no reply the oldest goes. */
    private fun throwAway(state: TableState<DuelData>, context: ReduceContext): Transition<TableState<DuelData>> {
        val data = state.data
        val card = state.sent(data.current) ?: data.of(data.current).hand.first()
        return endTurn(state, data.lose(data.current, card), context)
    }

    private fun passOn(
        state: TableState<DuelData>,
        data: DuelData,
        context: ReduceContext,
    ): Transition<TableState<DuelData>> {
        val next = data.order.after(data.current) { data.alive(it) }!!
        return state.to("turn", begin(data, next, context)).becomes()
    }

    override fun render(state: TableState<DuelData>, viewer: PlayerId?): TableView =
        duelView(table(state), state.data, state.kind(), viewer, viewer in expected(state))
}

/** Cards that need somebody to be aimed at. */
internal val AIMED = setOf(DuelKind.STRIKE, DuelKind.CHALLENGE, DuelKind.PICKPOCKET, DuelKind.DISARM)

/** Whom the card being played can be aimed at. */
internal fun DuelData.targets(): List<PlayerId> = play?.let { aimable(it.card.kind, it.from) }.orEmpty()

internal fun DuelData.aimable(kind: DuelKind, from: PlayerId): List<PlayerId> {
    val others = order.filter { it != from && alive(it) }
    fun holds(player: PlayerId) = of(player).hand.isNotEmpty() || of(player).gear.isNotEmpty()
    return when (kind) {
        DuelKind.STRIKE -> others.filter { fighters.reaches(order, from, it) }
        DuelKind.PICKPOCKET -> others.filter { holds(it) && fighters.distance(order, from, it) <= 1 }
        DuelKind.DISARM -> others.filter { holds(it) }
        else -> others
    }
}

/** Whether [player] may send [card] in this kind of step. */
internal fun DuelData.playable(step: String, player: PlayerId, card: DuelCard): Boolean {
    val kind = card.kind
    val fighter = of(player)
    return when (step) {
        "parry", "brawl" -> kind == DuelKind.PARRY

        "duel" -> kind == DuelKind.STRIKE

        "discard" -> true

        "turn" -> when (kind) {
            DuelKind.PARRY -> false
            DuelKind.DRINK -> fighter.life < fighter.maxLife
            DuelKind.STRIKE -> (!struck || fighter.hero == DuelHero.HOTHEAD) && aimable(kind, player).isNotEmpty()
            in AIMED -> aimable(kind, player).isNotEmpty()
            else -> true
        }

        else -> false
    }
}
