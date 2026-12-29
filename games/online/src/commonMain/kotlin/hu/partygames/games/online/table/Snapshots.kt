package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Grade
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId

/** A phone sends pictures of well under this many characters. */
private const val MAX_PHOTO = 150_000

/** How a JPEG starts in base64; anything else is not shown to the others. */
private const val JPEG = "/9j/"

private fun List<String>.arePhotos(most: Int) = size in 1..most && all { it.startsWith(JPEG) && it.length <= MAX_PHOTO }

object PhotoRules {
    /** How many pictures each player brings. */
    const val EACH = "photos"
}

data class Snapshot(val owner: PlayerId, val photo: String)

data class RouletteData(
    val each: Int,
    val photos: List<Snapshot> = emptyList(),
    val guesses: Map<PlayerId, Int> = emptyMap(),
)

/**
 * "Whose photo is this?": everyone hands in pictures of their own choosing, then they come up in random
 * order for the others to guess. Steps "send", then "guess N" and "show N".
 */
@Suppress("TooManyFunctions") // One function per hook of the template.
class WhosePhoto : TableGame<RouletteData>() {
    override val meta = meta("whose-photo", 3, 12)
    override val rules =
        schema(rounds(1, 2, 3, default = 1), RuleSetting.Choice(PhotoRules.EACH, listOf(1, 2, 3), 2))

    override fun deal(context: SetupContext) =
        RouletteData(context.rules.number(PhotoRules.EACH)) to context.rules.number(TableRules.ROUNDS)

    override fun open(state: TableState<RouletteData>, context: ReduceContext) =
        Opening(state.data.copy(photos = emptyList(), guesses = emptyMap()), "send")

    private fun index(state: TableState<RouletteData>) = state.step.substringAfter(' ', "").toIntOrNull() ?: 0

    private fun current(state: TableState<RouletteData>) = state.data.photos[index(state)]

    override fun expected(state: TableState<RouletteData>): Set<PlayerId> = when {
        state.step == "send" -> state.ids.toSet()
        state.step.startsWith("guess") -> state.ids.toSet() - current(state).owner
        else -> emptySet()
    }

    private fun suspects(state: TableState<RouletteData>, guesser: PlayerId) = state.ids - guesser

    override fun accepts(state: TableState<RouletteData>, player: PlayerId, values: List<String>): Boolean =
        if (state.step == "send") {
            values.arePhotos(state.data.each)
        } else {
            values.choice(suspects(state, player).size) != null
        }

    override fun resolve(
        state: TableState<RouletteData>,
        context: ReduceContext,
    ): Transition<TableState<RouletteData>> {
        if (state.step == "send") {
            val all = state.inputs.flatMap { (owner, photos) -> photos.map { Snapshot(owner, it) } }
            val data = state.data.copy(photos = all.shuffled(context.random))
            val next = state.copy(data = data, step = "guess 0")
            return if (all.isEmpty()) state.copy(finished = true).becomes() else next.becomes()
        }
        val guesses = state.inputs.mapValues { it.value.first().toInt() }
        val owner = current(state).owner
        val right = guesses.filter { (guesser, guess) -> suspects(state, guesser)[guess] == owner }.keys
        val wrong = guesses.keys - right
        return state.copy(data = state.data.copy(guesses = guesses), step = "show ${index(state)}")
            .plus(right.each(1) + (owner to wrong.size))
            .becomes(penalties(wrong, 1))
    }

    override fun proceed(
        state: TableState<RouletteData>,
        context: ReduceContext,
    ): Transition<TableState<RouletteData>>? {
        val next = index(state) + 1
        return if (next < state.data.photos.size) state.copy(step = "guess $next").becomes() else null
    }

    override fun render(state: TableState<RouletteData>, viewer: PlayerId?): TableView = when (state.step) {
        "send" -> table(state, title = text("Küldj képeket magadtól!", "Send in pictures of your own!"))
            .copy(task = Task.Photo(state.data.each))

        else -> picture(state, viewer)
    }

    private fun picture(state: TableState<RouletteData>, viewer: PlayerId?): TableView {
        val current = current(state)
        val view = table(state, info = text("Kié ez a kép?", "Whose photo is this?"))
            .copy(photos = listOf(current.photo))
        if (state.step.startsWith("guess")) {
            val task = viewer?.takeIf { it != current.owner }
                ?.let { guesser -> Task.Pick(suspects(state, guesser).map { same(state.name(it)) }) }
            return view.copy(task = task)
        }
        val right = state.data.guesses.filter { (guesser, guess) -> suspects(state, guesser)[guess] == current.owner }
        return view.copy(
            board = listOf(
                Line(same(state.name(current.owner)), strong = true),
                Line(text("Eltalálta: ${state.names(right.keys)}", "Guessed right: ${state.names(right.keys)}")),
            ),
        )
    }
}

data class ChallengeData(
    val deck: List<Card>,
    val seconds: Int,
    /** In the order they are numbered for the vote. */
    val photos: List<Snapshot> = emptyList(),
    val votes: Map<PlayerId, Int> = emptyMap(),
)

/** "Photograph something round and blue": everyone takes a picture, then votes. Steps "shoot", "vote", "reveal". */
@Suppress("TooManyFunctions") // One function per hook of the template.
class PhotoChallenge(private val cards: List<Card>) : TableGame<ChallengeData>() {
    override val meta = meta("photo-challenge", 3, 12)
    override fun swap(state: TableState<ChallengeData>, context: ReduceContext): ChallengeData? {
        val cards = state.data.deck.swapped(state.round)?.takeIf { state.step == "shoot" } ?: return null
        return state.data.copy(deck = cards)
    }
    override val rules =
        schema(
            rounds(3, 5, 8, default = 3),
            RuleSetting.Choice(TableRules.SECONDS, listOf(60, 90, 120), 60),
            Grade.setting,
        )

    override fun deal(context: SetupContext): Pair<ChallengeData, Int> {
        val deck = cards.dealt(context, context.rules.number(TableRules.ROUNDS))
        val rounds = minOf(context.rules.number(TableRules.ROUNDS), deck.size)
        return ChallengeData(deck, context.rules.number(TableRules.SECONDS)) to rounds
    }

    override fun open(state: TableState<ChallengeData>, context: ReduceContext) =
        Opening(state.data.copy(photos = emptyList(), votes = emptyMap()), "shoot")

    /** Everybody else's pictures, by their number in the full list. */
    private fun others(state: TableState<ChallengeData>, voter: PlayerId) =
        state.data.photos.indices.filter { state.data.photos[it].owner != voter }

    override fun expected(state: TableState<ChallengeData>): Set<PlayerId> = when (state.step) {
        "shoot" -> state.ids.toSet()
        "vote" -> state.ids.filter { others(state, it).isNotEmpty() }.toSet()
        else -> emptySet()
    }

    override fun accepts(state: TableState<ChallengeData>, player: PlayerId, values: List<String>): Boolean =
        if (state.step == "shoot") {
            values == listOf(Task.SKIP) || values.arePhotos(1)
        } else {
            values.choice(others(state, player).size) != null
        }

    override fun resolve(
        state: TableState<ChallengeData>,
        context: ReduceContext,
    ): Transition<TableState<ChallengeData>> {
        if (state.step == "shoot") {
            val taken = state.inputs.filterValues { it.arePhotos(1) }.map { (owner, it) -> Snapshot(owner, it.first()) }
            val data = state.data.copy(photos = taken.shuffled(context.random))
            return state.copy(data = data, step = if (taken.isEmpty()) "reveal" else "vote").becomes()
        }
        val votes = state.inputs.mapValues { (voter, values) -> others(state, voter)[values.first().toInt()] }
        val points = state.data.photos.mapIndexed { index, shot -> shot.owner to votes.values.count { it == index } }
        // Who got no vote at all drinks.
        val ignored = if (votes.isEmpty()) emptySet() else points.filter { it.second == 0 }.map { it.first }.toSet()
        return state.copy(data = state.data.copy(votes = votes), step = "reveal")
            .plus(points.toMap())
            .becomes(penalties(ignored, 1))
    }

    override fun render(state: TableState<ChallengeData>, viewer: PlayerId?): TableView {
        val prompt = state.data.deck.of(state.round).text
        val view = table(state, title = prompt)
        return when (state.step) {
            "shoot" -> view.copy(
                task = Task.Photo(count = 1, camera = true, seconds = state.data.seconds),
                info = text("Fotózd le, és küldd be!", "Photograph it and send it in!"),
            )

            "vote" -> {
                val choices = viewer?.let { voter ->
                    others(state, voter).map { text("${it + 1}. kép", "Photo ${it + 1}") }
                }
                view.copy(
                    info = text("Melyik a legjobb?", "Which one is best?"),
                    photos = state.data.photos.map { it.photo },
                    task = choices?.takeIf { it.isNotEmpty() }?.let { Task.Pick(it) },
                )
            }

            else -> revealed(state, view)
        }
    }

    private fun revealed(state: TableState<ChallengeData>, view: TableView): TableView {
        val counts = state.data.photos.indices.map { index -> state.data.votes.values.count { it == index } }
        val best = counts.maxOrNull() ?: 0
        return view.copy(
            photos = state.data.photos.map { it.photo },
            board = state.data.photos.mapIndexed { index, shot ->
                val name = state.name(shot.owner)
                val line = text("${index + 1}. $name: ${counts[index]}", "${index + 1}. $name: ${counts[index]}")
                Line(line, strong = best > 0 && counts[index] == best)
            },
        )
    }
}
