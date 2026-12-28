package hu.partygames.core.content

import hu.partygames.core.model.PartyProfile

/** Enough of one kind for the longest game. */
private const val ENOUGH = 60

/**
 * The fitting cards the group has not seen yet. Where fewer than [keep] of a kind are left, those seen
 * longest ago come back. [seen] holds the hash of the Hungarian text, the oldest first.
 */
fun List<Card>.fresh(seen: List<Int>, profile: PartyProfile, keep: Int = ENOUGH): List<Card> {
    val fitting = fitting(profile)
    if (seen.isEmpty()) return fitting
    val age = seen.withIndex().associate { it.value to it.index }
    val chosen = fitting.groupBy { it.tags }.values.flatMapTo(mutableSetOf()) { group ->
        val (old, new) = group.partition { it.text.hu.hashCode() in age }
        new + old.sortedBy { age.getValue(it.text.hu.hashCode()) }.take((keep - new.size).coerceAtLeast(0))
    }
    return fitting.filter { it in chosen }
}
