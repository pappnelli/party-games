package hu.partygames.core.model

import kotlinx.serialization.Serializable

/** Where the evening stands: nobody has begun it, it is going on, or it has been wound up. */
@Serializable
enum class EveningStage { BEFORE, ON, CLOSED }

/** An evening that is over; [at] is when it ended, in milliseconds since 1970. */
@Serializable
data class PastNight(
    val at: Long,
    val night: Map<String, NightRecord>,
    val together: Together = Together(),
    /** Everybody's team, if the teams stayed the same all evening. */
    val teams: Map<String, Int> = emptyMap(),
) {
    val games: Int get() = night.values.maxOfOrNull { it.games } ?: 0
    val leader: String? get() = night.leader()
}

/** The only one with the most points, if there is one. */
fun Map<String, NightRecord>.leader(): String? {
    val top = values.maxOfOrNull { it.points } ?: return null
    return filterValues { it.points == top }.keys.singleOrNull()?.takeIf { top > 0 }
}
