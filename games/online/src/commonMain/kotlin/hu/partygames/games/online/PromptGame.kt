package hu.partygames.games.online

import hu.partygames.core.content.Card
import hu.partygames.core.content.Grade
import hu.partygames.core.content.Heat
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.GameDefinition
import hu.partygames.core.engine.GameMeta
import hu.partygames.core.engine.GameView
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSchema
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.games.online.table.TypedText
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val MAX_ANSWER = 80

object PromptRules {
    const val ROUNDS = "rounds"
}

/** Everyone answers the same prompt on their own phone; what happens next depends on the mode. */
enum class PromptMode {
    /** The funniest answer gets the votes. */
    PUNCHLINE,

    /** Invent a believable lie, then find the true answer among them. Cards are "question|answer". */
    BLUFF,

    /** Score by answering what others answer. */
    HERD,
}

enum class PromptPhase { WRITE, VOTE, REVEAL }

data class AnswerOption(val text: LocalizedText, val authors: List<PlayerId>, val truth: Boolean = false)

data class PromptState(
    override val players: List<Player>,
    val deck: List<Card>,
    val round: Int = 1,
    val totalRounds: Int,
    val phase: PromptPhase = PromptPhase.WRITE,
    val answers: Map<PlayerId, String> = emptyMap(),
    val options: List<AnswerOption> = emptyList(),
    /** Voter to option index. */
    val votes: Map<PlayerId, Int> = emptyMap(),
    override val scores: Map<PlayerId, Int> = emptyMap(),
    override val finished: Boolean = false,
) : GameView {
    /** Players with something to choose between: not their own answer, and not already knowing the truth. */
    val voters: List<PlayerId>
        get() = players.map { it.id }.filter { id ->
            id != about && options.any { id !in it.authors } && options.none { it.truth && id in it.authors }
        }

    /** The player the card is about: they know the answer, so they sit this round out. */
    val about: PlayerId? get() = deck.firstOrNull()?.tags?.firstOrNull { it.startsWith(ABOUT) }
        ?.let { PlayerId(it.removePrefix(ABOUT)) }
}

internal const val ABOUT = "about:"

@Serializable
data class OptionView(
    val text: LocalizedText,
    val mine: Boolean,
    /** Filled in only when the round is revealed, like [truth] and [voters]. */
    val authors: List<PlayerId> = emptyList(),
    val truth: Boolean = false,
    val voters: List<PlayerId> = emptyList(),
)

@Serializable
data class PromptView(
    override val players: List<Player>,
    val mode: PromptMode,
    val prompt: LocalizedText,
    val round: Int,
    val totalRounds: Int,
    val phase: PromptPhase,
    /** Who has already answered, who has voted, and who may vote. */
    val answered: Set<PlayerId>,
    val voted: Set<PlayerId>,
    val voters: List<PlayerId>,
    val options: List<OptionView>,
    override val scores: Map<PlayerId, Int>,
    override val finished: Boolean,
    val about: PlayerId? = null,
    /** The answers on the screen that players typed, for the translate button. */
    val typed: List<TypedText> = emptyList(),
) : GameView

@Serializable
sealed interface PromptAction {
    @Serializable
    @SerialName("answer")
    data class Answer(val player: PlayerId, val text: String) : PromptAction

    @Serializable
    @SerialName("vote")
    data class Vote(val player: PlayerId, val option: Int) : PromptAction

    /** The host moves on without those who are still thinking. */
    @Serializable
    @SerialName("close")
    data object Close : PromptAction

    @Serializable
    @SerialName("next")
    data object Next : PromptAction

    @Serializable
    @SerialName("end")
    data object End : PromptAction
}

val PromptAction.actor: PlayerId?
    get() = when (this) {
        is PromptAction.Answer -> player
        is PromptAction.Vote -> player
        else -> null
    }

/** "Same answer" ignores case, spaces and punctuation. */
internal fun normalise(text: String): String = text.lowercase().filter { it.isLetterOrDigit() }

/** The true answer of a profile card was typed by the player it is about. */
private fun typed(state: PromptState): List<TypedText> = state.options.mapNotNull { option ->
    val author = if (option.truth) state.about ?: option.authors.firstOrNull() else option.authors.firstOrNull()
    val words = option.text.takeIf { it.hu == it.en }
    val language = state.players.firstOrNull { it.id == author }?.language
    if (words == null || language == null) null else TypedText(words.hu, language)
}

class PromptGame(private val id: String, private val mode: PromptMode, private val cards: List<Card>) :
    GameDefinition<PromptState, PromptAction, PromptView> {
    override val meta = GameMeta(id = id, minPlayers = 3, maxPlayers = 20)

    override val rules = RuleSchema(
        listOf(
            RuleSetting.Choice(PromptRules.ROUNDS, listOf(3, 5, 8), default = 5),
            // Facts are easy or hard to fake; the other prompts are mild or daring.
            if (mode == PromptMode.BLUFF) Grade.setting else Heat.setting,
        ),
    )

    override fun setup(context: SetupContext): PromptState {
        val general = cards.dealt(context, context.rules.number(PromptRules.ROUNDS))
        val deck = if (mode == PromptMode.BLUFF) mixed(general, personalCards(context)) else general
        return PromptState(
            players = context.players,
            deck = deck,
            totalRounds = minOf(context.rules.number(PromptRules.ROUNDS), deck.size),
            finished = deck.isEmpty(),
        )
    }

    override fun reduce(state: PromptState, action: PromptAction, context: ReduceContext): Transition<PromptState> {
        if (state.finished) return Transition(state)
        return when (action) {
            is PromptAction.Answer -> answer(state, action, context)
            is PromptAction.Vote -> vote(state, action)
            PromptAction.Close -> close(state, context)
            PromptAction.Next -> Transition(next(state))
            PromptAction.End -> Transition(state.copy(finished = true))
        }
    }

    private fun answer(
        state: PromptState,
        action: PromptAction.Answer,
        context: ReduceContext,
    ): Transition<PromptState> {
        val text = action.text.trim().take(MAX_ANSWER)
        val known = state.players.any { it.id == action.player }
        val allowed = state.phase == PromptPhase.WRITE && known && action.player != state.about
        if (!allowed || text.isEmpty()) return Transition(state)
        val updated = state.copy(answers = state.answers + (action.player to text))
        val writers = state.players.size - if (state.about == null) 0 else 1
        return if (updated.answers.size == writers) close(updated, context) else Transition(updated)
    }

    private fun vote(state: PromptState, action: PromptAction.Vote): Transition<PromptState> {
        val option = state.options.getOrNull(action.option)
        val allowed = state.phase == PromptPhase.VOTE && action.player in state.voters
        if (!allowed || option == null || action.player in option.authors) return Transition(state)
        val updated = state.copy(votes = state.votes + (action.player to action.option))
        return if (updated.votes.size == updated.voters.size) reveal(updated) else Transition(updated)
    }

    private fun close(state: PromptState, context: ReduceContext): Transition<PromptState> = when {
        state.phase == PromptPhase.VOTE -> reveal(state)

        state.phase != PromptPhase.WRITE || state.answers.isEmpty() -> Transition(state)

        else -> {
            val written = state.copy(options = options(state, context), phase = PromptPhase.VOTE)
            if (mode == PromptMode.HERD || written.voters.isEmpty()) reveal(written) else Transition(written)
        }
    }

    /** Identical answers become one option with several authors. */
    private fun options(state: PromptState, context: ReduceContext): List<AnswerOption> {
        val written = state.answers.entries.groupBy { normalise(it.value) }.values.map { same ->
            val text = same.first().value
            AnswerOption(LocalizedText(text, text), same.map { it.key })
        }
        if (mode != PromptMode.BLUFF) return written.shuffled(context.random)

        val answer = state.deck.first().text
        val truth = LocalizedText(answer.hu.substringAfter('|'), answer.en.substringAfter('|'))
        val right = setOf(normalise(truth.hu), normalise(truth.en))
        val (knew, lies) = written.partition { normalise(it.text.hu) in right }
        return (lies + AnswerOption(truth, knew.flatMap { it.authors }, truth = true)).shuffled(context.random)
    }

    private fun reveal(state: PromptState): Transition<PromptState> {
        val result = score(mode, state)
        val scores = result.points.entries.fold(state.scores) { all, (player, points) ->
            all + (player to (all[player] ?: 0) + points)
        }
        return Transition(state.copy(phase = PromptPhase.REVEAL, scores = scores), result.penalties)
    }

    private fun next(state: PromptState): PromptState = when {
        state.phase != PromptPhase.REVEAL -> state

        state.round >= state.totalRounds -> state.copy(finished = true)

        else -> state.copy(
            deck = state.deck.drop(1),
            round = state.round + 1,
            phase = PromptPhase.WRITE,
            answers = emptyMap(),
            options = emptyList(),
            votes = emptyMap(),
        )
    }

    override fun publicView(state: PromptState) = view(state, null)

    override fun playerView(state: PromptState, player: PlayerId) = view(state, player)

    private fun view(state: PromptState, viewer: PlayerId?): PromptView {
        val revealed = state.phase == PromptPhase.REVEAL
        val card = state.deck.first().text
        val prompt = if (mode == PromptMode.BLUFF) {
            LocalizedText(card.hu.substringBefore('|'), card.en.substringBefore('|'))
        } else {
            card
        }
        return PromptView(
            players = state.players,
            mode = mode,
            prompt = prompt,
            round = state.round,
            totalRounds = state.totalRounds,
            phase = state.phase,
            answered = state.answers.keys,
            voted = state.votes.keys,
            voters = state.voters,
            options = state.options.mapIndexed { index, option ->
                OptionView(
                    text = option.text,
                    mine = viewer in option.authors,
                    authors = if (revealed) option.authors else emptyList(),
                    truth = revealed && option.truth,
                    voters = if (revealed) state.votes.filterValues { it == index }.keys.toList() else emptyList(),
                )
            },
            scores = state.scores,
            finished = state.finished,
            about = state.about,
            typed = typed(state),
        )
    }
}
