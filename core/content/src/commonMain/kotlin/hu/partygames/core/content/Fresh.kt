package hu.partygames.core.content

import hu.partygames.core.model.PartyProfile

/** Enough of one kind for the longest game. */
private const val ENOUGH = 40

/** Easy, medium and hard. */
private const val LEVELS = 3

/**
 * The fitting cards the group has not seen yet. Where fewer than [keep] of a kind are left, those seen
 * longest ago come back, but never the more recently seen half. [seen] holds the hash of the Hungarian
 * text, the oldest first.
 */
fun List<Card>.fresh(seen: List<Int>, profile: PartyProfile, keep: Int = ENOUGH): List<Card> {
    val fitting = fitting(profile)
    if (seen.isEmpty()) return fitting
    val age = seen.withIndex().associate { it.value to it.index }
    fun left(keep: Int, kind: (Card) -> Any) = fitting.groupBy(kind).values.flatMap { group ->
        val (old, new) = group.partition { it.text.hu.hashCode() in age }
        new + old.sortedBy { age.getValue(it.text.hu.hashCode()) }
            .take((keep - new.size).coerceIn(0, (old.size + 1) / 2))
    }
    // A game may be asked for one level only, so none of the levels runs out either.
    val few = keep / LEVELS
    val chosen = (
        left(keep) {
            it.tags
        } + left(few) { it.tags to it.level } + left(few) { it.tags to it.spice }
        ).toSet()
    return fitting.filter { it in chosen }
}
