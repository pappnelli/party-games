package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.Effect
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId
import kotlin.random.Random

private const val BOUNTY = 3

/** A card still being played out: who it is aimed at. */
data class Play(val card: DuelCard, val from: PlayerId, val targets: Set<PlayerId> = emptySet())

/** Everything on the table, and the moves that change it. */
data class DuelData(
    /** In seating order. */
    val fighters: Map<PlayerId, Fighter>,
    val names: Map<PlayerId, String>,
    val deck: List<DuelCard> = emptyList(),
    val discard: List<DuelCard> = emptyList(),
    val current: PlayerId,
    val struck: Boolean = false,
    val play: Play? = null,
    /** In a challenge: whose turn it is to answer with a strike. */
    val duellist: PlayerId? = null,
    val log: List<LocalizedText> = emptyList(),
    val moves: Int = 0,
) {
    val order: List<PlayerId> get() = fighters.keys.toList()

    fun of(player: PlayerId) = fighters.getValue(player)

    fun name(player: PlayerId) = names.getValue(player)

    fun alive(player: PlayerId) = of(player).alive

    fun with(player: PlayerId, change: Fighter.() -> Fighter) =
        copy(fighters = fighters + (player to of(player).change()))

    fun told(hu: String, en: String) = copy(log = (log + text(hu, en)).takeLast(LOG))

    fun draw(player: PlayerId, count: Int, random: Random): DuelData {
        var deck = deck
        var discard = discard
        val taken = mutableListOf<DuelCard>()
        repeat(count) {
            if (deck.isEmpty()) {
                deck = discard.shuffled(random)
                discard = emptyList()
            }
            deck.firstOrNull()?.let {
                taken += it
                deck = deck.drop(1)
            }
        }
        return copy(deck = deck, discard = discard).with(player) { copy(hand = hand + taken) }
    }

    /** Takes [card] from the player, wherever they have it, and throws it away. */
    fun lose(player: PlayerId, card: DuelCard) =
        with(player) { copy(hand = hand - card, gear = gear - card) }.copy(discard = discard + card)

    /** One wound. Whoever falls shows their cards to the discard pile; [by] is who did it. */
    fun hurt(victim: PlayerId, by: PlayerId?, random: Random): Pair<DuelData, List<Effect>> {
        var next = with(victim) { copy(life = life - 1) }
        if (next.alive(victim)) {
            if (next.of(victim).hero == DuelHero.TOUGH) next = next.draw(victim, 1, random)
            return next to penalties(listOf(victim), 1)
        }
        return next.fallen(victim, by, random) to penalties(listOf(victim), 2)
    }

    private fun fallen(victim: PlayerId, by: PlayerId?, random: Random): DuelData {
        val role = of(victim).role
        var next = stripped(victim)
            .told("${name(victim)} kiesett: ${role.label.hu}", "${name(victim)} is out: ${role.label.en}")
        val killer = by?.takeIf { it != victim && next.alive(it) }
        if (killer != null && role == DuelRole.OUTLAW) next = next.draw(killer, BOUNTY, random)
        if (killer != null && role == DuelRole.GUARD && next.of(killer).role == DuelRole.CAPTAIN) {
            next = next.stripped(killer)
        }
        return next
    }

    private fun stripped(player: PlayerId): DuelData {
        val cards = of(player).hand + of(player).gear
        return with(player) { copy(hand = emptyList(), gear = emptyList()) }.copy(discard = discard + cards)
    }

    private companion object {
        const val LOG = 4
    }
}
