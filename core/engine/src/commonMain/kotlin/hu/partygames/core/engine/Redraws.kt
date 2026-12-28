package hu.partygames.core.engine

/** A game whose card the group may trade for another one, at no cost. */
interface Redraws<S : Any> {
    /** The state with another card, or null where the card can no longer be traded. */
    fun redraw(state: S, context: ReduceContext): S?
}

/** The same cards with the first one moved to the back, so none is lost. */
fun <T> List<T>.nextCard(): List<T> = drop(1) + take(1)
