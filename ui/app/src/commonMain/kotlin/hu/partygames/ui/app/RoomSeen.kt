package hu.partygames.ui.app

/** As many as a message to the server may carry without getting large. */
private const val SENT = 2_000

/** The cards this phone has shown lately, so that a room starts with others. */
internal fun AppController.seenForRoom(): List<Int> = badCards.seen.takeLast(SENT)
