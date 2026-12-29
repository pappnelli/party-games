package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Heat
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId

private const val MAX_ANSWER = 80

/** A post: somebody's innocent answer under a frame and a question they never saw. */
data class Post(val victim: PlayerId, val twister: PlayerId, val answer: String, val twist: String)

data class ContextData(
    val questions: List<Card>,
    val frames: List<Card>,
    val answers: Map<PlayerId, String> = emptyMap(),
    /** Whose answer each player twists, and into what frame. */
    val targets: Map<PlayerId, PlayerId> = emptyMap(),
    val framed: Map<PlayerId, Card> = emptyMap(),
    val posts: List<Post> = emptyList(),
    val votes: Map<PlayerId, Int> = emptyMap(),
)

/**
 * "Out of context": answer something innocent, then someone else puts your answer where it sounds awful.
 * Steps "write", "twist", "vote", "reveal". Cards are tagged "question" or "frame".
 */
@Suppress("TooManyFunctions") // One function per hook of the template.
class OutOfContext(private val cards: List<Card>) : TableGame<ContextData>() {
    override val meta = meta("out-of-context", 3, 12)
    override fun swap(state: TableState<ContextData>, context: ReduceContext): ContextData? {
        val cards = state.data.questions.swapped(state.round)?.takeIf { state.step == "write" } ?: return null
        return state.data.copy(questions = cards)
    }

    override val rules = schema(rounds(1, 3, 5, default = 3), Heat.setting)

    override fun deal(context: SetupContext): Pair<ContextData, Int> {
        val (frames, asked) = cards.partition { "frame" in it.tags }
        val questions = asked.dealt(context, context.rules.number(TableRules.ROUNDS))
        val rounds = minOf(context.rules.number(TableRules.ROUNDS), questions.size)
        return ContextData(questions, frames.shuffledFor(context)) to if (frames.isEmpty()) 0 else rounds
    }

    override fun open(state: TableState<ContextData>, context: ReduceContext): Opening<ContextData> {
        // Round the table: everyone twists the next player of a shuffled circle.
        val circle = state.ids.shuffled(context.random)
        val targets = circle.indices.associate { circle[it] to circle[(it + 1) % circle.size] }
        val frames = state.data.frames.shuffled(context.random)
        val framed = state.ids.mapIndexed { index, player -> player to frames[index % frames.size] }.toMap()
        return Opening(
            ContextData(state.data.questions, state.data.frames, targets = targets, framed = framed),
            "write",
        )
    }

    override fun expected(state: TableState<ContextData>): Set<PlayerId> =
        if (state.step == "reveal") emptySet() else state.ids.toSet()

    /** The posts a player may vote for: not their own work. */
    private fun others(state: TableState<ContextData>, voter: PlayerId) =
        state.data.posts.indices.filter { state.data.posts[it].twister != voter }

    override fun accepts(state: TableState<ContextData>, player: PlayerId, values: List<String>): Boolean =
        if (state.step == "vote") {
            values.choice(others(state, player).size) != null
        } else {
            values.firstOrNull()?.isNotBlank() == true
        }

    private fun written(state: TableState<ContextData>, player: PlayerId) =
        state.inputs[player]?.first()?.trim()?.take(MAX_ANSWER)

    override fun resolve(state: TableState<ContextData>, context: ReduceContext): Transition<TableState<ContextData>> {
        val data = state.data
        return when (state.step) {
            "write" -> {
                val answers = state.ids.associateWith { written(state, it) ?: "…" }
                state.copy(data = data.copy(answers = answers), step = "twist").becomes()
            }

            "twist" -> {
                val posts = state.ids.map { twister ->
                    val victim = data.targets.getValue(twister)
                    Post(victim, twister, data.answers.getValue(victim), written(state, twister) ?: "…")
                }.shuffled(context.random)
                state.copy(data = data.copy(posts = posts), step = "vote").becomes()
            }

            else -> vote(state)
        }
    }

    private fun vote(state: TableState<ContextData>): Transition<TableState<ContextData>> {
        val votes = state.inputs.mapValues { (voter, values) -> others(state, voter)[values.first().toInt()] }
        val points = votes.values.groupingBy { state.data.posts[it].twister }.eachCount()
        val victims = votes.values.mostChosen().map { state.data.posts[it].victim }
        return state.copy(data = state.data.copy(votes = votes), step = "reveal")
            .plus(points)
            .becomes(penalties(victims.distinct(), 1))
    }

    private fun postText(state: TableState<ContextData>, post: Post): LocalizedText {
        val frame = state.data.framed.getValue(post.twister).text
        val name = state.name(post.victim)
        val body = "„${post.twist}”\n$name: „${post.answer}”"
        return text("${frame.hu}\n$body", "${frame.en}\n$body")
    }

    override fun render(state: TableState<ContextData>, viewer: PlayerId?): TableView {
        val question = state.data.questions.of(state.round).text
        return when (state.step) {
            "write" -> table(state, title = question).copy(
                info = text("Válaszolj őszintén. Vagy majdnem.", "Answer honestly. Or nearly."),
                task = Task.Write(listOf(text("A válaszod", "Your answer"))),
            )

            "twist" -> twisting(state, viewer)

            "vote" -> table(state, title = text("Melyik a legjobb?", "Which one is best?")).copy(
                task = viewer?.let { voter ->
                    Task.Pick(others(state, voter).map { postText(state, state.data.posts[it]) })
                },
                board = state.data.posts.map { Line(postText(state, it)) },
            )

            else -> reveal(state)
        }
    }

    private fun twisting(state: TableState<ContextData>, viewer: PlayerId?): TableView {
        val view = table(state, title = text("Forgasd ki!", "Twist it!"))
        if (viewer == null) return view.copy(info = text("Mindenki kiforgat egy választ.", "Everyone twists one."))
        val victim = state.data.targets.getValue(viewer)
        val answer = state.data.answers.getValue(victim)
        val frame = state.data.framed.getValue(viewer).text
        val name = state.name(victim)
        return view.copy(
            info = frame,
            secret = listOf(text("$name válasza: „$answer”", "$name answered: “$answer”")),
            task = Task.Write(listOf(text("Mire válaszolta ezt?", "What was the question?"))),
        )
    }

    private fun reveal(state: TableState<ContextData>): TableView {
        val question = state.data.questions.of(state.round).text
        val counts = state.data.votes.values.groupingBy { it }.eachCount()
        val board = state.data.posts.withIndex().sortedByDescending { counts[it.index] ?: 0 }.map { (index, post) ->
            val by = state.name(post.twister)
            val votes = counts[index] ?: 0
            Line(postText(state, post), listOf(text("$by · $votes szavazat", "$by · $votes votes")), strong = votes > 0)
        }
        return table(state, title = text("Az eredeti kérdés:", "The real question:"), info = question)
            .copy(board = board)
    }
}
