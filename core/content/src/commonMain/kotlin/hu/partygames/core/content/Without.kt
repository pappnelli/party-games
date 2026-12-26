package hu.partygames.core.content

/** A kind of card is never thinned below this many: a game must not run dry because of marks. */
private const val KEEP_AT_LEAST = 10

/**
 * Leaves out the cards the group marked as bad, kind by kind (the first tag). If a kind would get too
 * small, all of it stays.
 */
fun List<Card>.without(bad: Set<String>): List<Card> {
    if (bad.isEmpty()) return this
    val kinds = groupBy { it.tags.firstOrNull() }
    val thinned = kinds.filterValues { cards -> cards.count { it.text.hu !in bad } >= KEEP_AT_LEAST }.keys
    return filterNot { it.text.hu in bad && it.tags.firstOrNull() in thinned }
}
