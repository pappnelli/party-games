package hu.partygames.core.model

import kotlinx.serialization.Serializable

/** Games never say "drink 2 sips"; they report an abstract consequence that the profile translates. */
@Serializable
data class Consequence(val target: PlayerId, val weight: Int) {
    init {
        require(weight > 0) { "Weight must be positive" }
    }
}

sealed interface Penalty {
    data class Sips(val count: Int) : Penalty
    data class Points(val lost: Int) : Penalty
}

fun Consequence.toPenalty(profile: PartyProfile): Penalty = when (profile.drinking) {
    0 -> Penalty.Points(weight)
    1 -> Penalty.Sips((weight + 1) / 2)
    2 -> Penalty.Sips(weight)
    else -> Penalty.Sips((weight * 3 + 1) / 2)
}

@Serializable
data class Scoreboard(
    val sips: Map<PlayerId, Int> = emptyMap(),
    val lostPoints: Map<PlayerId, Int> = emptyMap(),
) {
    fun apply(consequence: Consequence, profile: PartyProfile): Scoreboard =
        when (val penalty = consequence.toPenalty(profile)) {
            is Penalty.Sips -> copy(sips = sips.add(consequence.target, penalty.count))
            is Penalty.Points -> copy(lostPoints = lostPoints.add(consequence.target, penalty.lost))
        }

    /** A water break is due every [WATER_BREAK_EVERY] sips. */
    fun needsWater(player: PlayerId, before: Scoreboard): Boolean =
        (sips[player] ?: 0) / WATER_BREAK_EVERY > (before.sips[player] ?: 0) / WATER_BREAK_EVERY

    private fun Map<PlayerId, Int>.add(id: PlayerId, amount: Int) = this + (id to (this[id] ?: 0) + amount)

    companion object {
        const val WATER_BREAK_EVERY = 10
    }
}
