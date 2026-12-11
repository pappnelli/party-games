package hu.partygames.games.online

import hu.partygames.core.engine.Effect
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId

private const val TRUTH_POINTS = 2

internal class RoundResult(val points: Map<PlayerId, Int>, val penalties: List<Effect>)

internal fun score(mode: PromptMode, state: PromptState): RoundResult = when (mode) {
    PromptMode.PUNCHLINE -> punchline(state)
    PromptMode.BLUFF -> bluff(state)
    PromptMode.HERD -> herd(state)
}

private fun MutableMap<PlayerId, Int>.add(player: PlayerId, points: Int) {
    this[player] = (this[player] ?: 0) + points
}

/** A point per vote; an answer nobody liked costs a sip. */
private fun punchline(state: PromptState): RoundResult {
    val points = mutableMapOf<PlayerId, Int>()
    state.votes.values.forEach { index -> state.options[index].authors.forEach { points.add(it, 1) } }
    val ignored = state.answers.keys.filter { it !in points }
    return RoundResult(points, if (state.votes.isEmpty()) emptyList() else penalties(ignored, 1))
}

/** Finding the truth is worth two, fooling somebody one; whoever is fooled drinks. */
private fun bluff(state: PromptState): RoundResult {
    val points = mutableMapOf<PlayerId, Int>()
    val fooled = mutableListOf<PlayerId>()
    state.options.filter { it.truth }.flatMap { it.authors }.forEach { points.add(it, TRUTH_POINTS) }
    state.votes.forEach { (voter, index) ->
        val option = state.options[index]
        if (option.truth) {
            points.add(voter, TRUTH_POINTS)
        } else {
            fooled += voter
            option.authors.forEach { points.add(it, 1) }
        }
    }
    return RoundResult(points, penalties(fooled, 1))
}

/** The biggest groups score; whoever stands alone drinks. */
private fun herd(state: PromptState): RoundResult {
    val biggest = state.options.maxOf { it.authors.size }
    if (biggest < 2) return RoundResult(emptyMap(), emptyList())
    val herd = state.options.filter { it.authors.size == biggest }.flatMap { it.authors }
    val alone = state.options.filter { it.authors.size == 1 }.flatMap { it.authors }
    return RoundResult(herd.associateWith { 1 }, penalties(alone, 1))
}
