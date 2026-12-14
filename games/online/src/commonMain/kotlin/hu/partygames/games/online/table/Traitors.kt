package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId

/** The hidden team both modes of "Traitors" are built on: from five to ten players. */
internal const val TRAITORS_MIN = 5
internal const val TRAITORS_MAX = 10

private const val WIN_POINTS = 2

/** How many of the players are secretly against the rest. */
internal fun traitorCount(players: Int): Int = when {
    players <= 6 -> 2
    players <= 9 -> 3
    else -> 4
}

internal fun drawTraitors(context: SetupContext): List<PlayerId> =
    context.players.map { it.id }.shuffled(context.random).take(traitorCount(context.players.size))

/** Points for the winning side and a sip for the other. */
internal fun <D : Any> TableState<D>.sideWins(
    data: D,
    step: String,
    traitors: Set<PlayerId>,
    loyalWon: Boolean,
): Transition<TableState<D>> {
    val winners = if (loyalWon) ids - traitors else ids.filter { it in traitors }
    return copy(data = data, step = step).plus(winners.each(WIN_POINTS)).becomes(penalties(ids - winners.toSet(), 1))
}

/** Who was on which side, for the last screen. */
internal fun <D : Any> TableState<D>.sides(
    traitors: Set<PlayerId>,
    loyalWon: Boolean,
    boss: PlayerId? = null,
): List<Line> = listOfNotNull(
    Line(text("Árulók: ${names(traitors)}", "Traitors: ${names(traitors)}"), strong = !loyalWon),
    boss?.let { Line(text("A kalózvezér: ${name(it)}", "The pirate chief: ${name(it)}")) },
    Line(text("Hűségesek: ${names(ids - traitors)}", "Loyal: ${names(ids - traitors)}"), strong = loyalWon),
)

internal fun winnerTitle(loyalWon: Boolean): LocalizedText = if (loyalWon) {
    text("A hűségesek nyertek!", "The loyal crew wins!")
} else {
    text("Az árulók nyertek!", "The traitors win!")
}
