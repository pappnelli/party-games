package hu.partygames.games.online.table

import hu.partygames.core.content.Card
import hu.partygames.core.content.Grade
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.content.dealt
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId

private const val SPY_POINTS = 2
private const val CAUGHT_WEIGHT = 3

data class ImpostorData(
    val deck: List<Card>,
    val seconds: Int,
    val impostor: PlayerId? = null,
    /** Index of the secret word, or of each player's role at the place. */
    val secret: Int = 0,
    val accused: Set<PlayerId> = emptySet(),
    val impostorWon: Boolean = false,
)

/** "Name: a, b, c" cards: the name and the list. */
private fun Card.heading() = LocalizedText(text.hu.substringBefore(':'), text.en.substringBefore(':'))

private fun Card.entries(): List<LocalizedText> {
    val hu = text.hu.substringAfter(':').split(',').map { it.trim() }
    val en = text.en.substringAfter(':').split(',').map { it.trim() }
    return hu.indices.map { LocalizedText(hu[it], en.getOrElse(it) { hu[it] }) }
}

/**
 * Everyone but one knows the secret: read it, talk, vote, and the caught impostor gets one guess.
 * Steps: "read", "talk", "vote", "guess", "reveal".
 */
@Suppress("TooManyFunctions") // One function per hook of the template.
abstract class ImpostorGame(private val cards: List<Card>) : TableGame<ImpostorData>() {
    override val rules = schema(
        rounds(3, 5, 8, default = 3),
        RuleSetting.Choice(TableRules.SECONDS, listOf(180, 300, 480), 300),
        Grade.setting,
    )

    protected abstract fun secretOf(state: TableState<ImpostorData>, player: PlayerId): List<LocalizedText>

    /** What the caught impostor chooses from, and the right one. */
    protected abstract fun guesses(state: TableState<ImpostorData>): Pair<List<LocalizedText>, Int>

    protected abstract fun secretIndex(card: Card, context: ReduceContext): Int

    override fun deal(context: SetupContext): Pair<ImpostorData, Int> {
        val deck = cards.dealt(context, context.rules.number(TableRules.ROUNDS))
        return ImpostorData(deck, context.rules.number(TableRules.SECONDS)) to
            minOf(context.rules.number(TableRules.ROUNDS), deck.size)
    }

    override fun swap(state: TableState<ImpostorData>, context: ReduceContext): ImpostorData? {
        val cards = state.data.deck.swapped(state.round)?.takeIf { state.step == "read" } ?: return null
        return reopened(state, state.data.copy(deck = cards), context)
    }

    override fun open(state: TableState<ImpostorData>, context: ReduceContext) = Opening(
        state.data.copy(
            impostor = state.ids.random(context.random),
            secret = secretIndex(state.data.deck.of(state.round), context),
            accused = emptySet(),
            impostorWon = false,
        ),
        "read",
    )

    override fun expected(state: TableState<ImpostorData>): Set<PlayerId> = when (state.step) {
        "read", "vote" -> state.ids.toSet()
        "guess" -> setOfNotNull(state.data.impostor)
        else -> emptySet()
    }

    override fun proceed(state: TableState<ImpostorData>, context: ReduceContext) =
        if (state.step == "talk") state.copy(step = "vote").becomes() else null

    private fun suspects(state: TableState<ImpostorData>, voter: PlayerId) = state.ids - voter

    override fun accepts(state: TableState<ImpostorData>, player: PlayerId, values: List<String>): Boolean {
        val size = when (state.step) {
            "vote" -> state.players.size - 1
            "guess" -> guesses(state).first.size
            else -> 1
        }
        return values.choice(size) != null
    }

    override fun resolve(
        state: TableState<ImpostorData>,
        context: ReduceContext,
    ): Transition<TableState<ImpostorData>> = when (state.step) {
        "read" -> state.copy(step = "talk").becomes()

        "vote" -> {
            val accused = state.inputs.map { (voter, values) -> suspects(state, voter)[values.first().toInt()] }
                .mostChosen()
            val voted = state.copy(data = state.data.copy(accused = accused))
            // Caught only if the impostor alone got the most votes.
            if (accused == setOf(state.data.impostor)) voted.copy(step = "guess").becomes() else end(voted, true)
        }

        else -> end(state, state.inputs[state.data.impostor]?.first()?.toInt() == guesses(state).second)
    }

    private fun end(state: TableState<ImpostorData>, impostorWon: Boolean): Transition<TableState<ImpostorData>> {
        val impostor = state.data.impostor!!
        val others = state.ids - impostor
        val points = if (impostorWon) mapOf(impostor to SPY_POINTS) else others.each(1)
        val penalty = if (impostorWon) penalties(others, 1) else penalties(listOf(impostor), CAUGHT_WEIGHT)
        return state.copy(data = state.data.copy(impostorWon = impostorWon), step = "reveal")
            .plus(points)
            .becomes(penalty)
    }

    private fun listed(state: TableState<ImpostorData>): LocalizedText {
        val options = guesses(state).first
        return LocalizedText(options.joinToString { it.hu }, options.joinToString { it.en })
    }

    override fun render(state: TableState<ImpostorData>, viewer: PlayerId?): TableView {
        val impostor = state.data.impostor!!
        // The list of possible secrets is public: the big screen shows it while people talk.
        val public = if (viewer == null && state.step != "reveal") listOf(Line(listed(state))) else emptyList()
        val view = table(state).copy(secret = viewer?.let { secretOf(state, it) }.orEmpty(), board = public)
        return when (state.step) {
            "read" -> view.copy(title = text("Olvasd el titokban!", "Read it in secret!"), task = Ready)

            "talk" -> view.copy(
                title = text("Beszélgessetek!", "Talk!"),
                info = text("Ha elég volt, a házigazda indítja a szavazást.", "The host starts the vote."),
                seconds = state.data.seconds,
            )

            "vote" -> view.copy(
                title = text("Ki a kakukk?", "Who is the impostor?"),
                task = viewer?.let { voter -> Task.Pick(suspects(state, voter).map { same(state.name(it)) }) },
            )

            "guess" -> view.copy(
                title = text("Lebukott: ${state.name(impostor)}!", "Caught: ${state.name(impostor)}!"),
                info = text("Utolsó esély: mi volt a titok?", "Last chance: what was the secret?"),
                task = Task.Pick(guesses(state).first),
            )

            else -> {
                val (options, right) = guesses(state)
                view.copy(
                    title = if (state.data.impostorWon) {
                        text("${state.name(impostor)} nyert!", "${state.name(impostor)} wins!")
                    } else {
                        text("${state.name(impostor)} veszített!", "${state.name(impostor)} loses!")
                    },
                    board = listOf(Line(options[right], strong = true)),
                )
            }
        }
    }
}

class ChameleonNet(cards: List<Card>) : ImpostorGame(cards) {
    override val meta = meta("chameleon", 3, 12)

    override fun secretIndex(card: Card, context: ReduceContext) = card.entries().indices.random(context.random)

    override fun guesses(state: TableState<ImpostorData>) =
        state.data.deck.of(state.round).entries() to state.data.secret

    override fun secretOf(state: TableState<ImpostorData>, player: PlayerId): List<LocalizedText> {
        val card = state.data.deck.of(state.round)
        val topic = card.heading()
        val words = card.entries()
        val list = LocalizedText(words.joinToString { it.hu }, words.joinToString { it.en })
        val role = if (player == state.data.impostor) {
            text("Te vagy a kakukktojás! Blöffölj!", "You are the chameleon! Bluff!")
        } else {
            val word = words[state.data.secret]
            text("A titkos szó: ${word.hu}", "The secret word: ${word.en}")
        }
        return listOf(role, text("${topic.hu}: ${list.hu}", "${topic.en}: ${list.en}"))
    }
}

class SpyNet(private val places: List<Card>) : ImpostorGame(places) {
    override val meta = meta("spy", 3, 12)

    override fun secretIndex(card: Card, context: ReduceContext) = context.random.nextInt(card.entries().size)

    override fun guesses(state: TableState<ImpostorData>): Pair<List<LocalizedText>, Int> {
        val names = state.data.deck.sortedBy { it.id }.map { it.heading() }
        return names to names.indexOf(state.data.deck.of(state.round).heading())
    }

    override fun secretOf(state: TableState<ImpostorData>, player: PlayerId): List<LocalizedText> {
        if (player == state.data.impostor) {
            val all = guesses(state).first
            return listOf(
                text("Te vagy a kém! Találd ki a helyet!", "You are the spy! Find out the place!"),
                LocalizedText(all.joinToString { it.hu }, all.joinToString { it.en }),
            )
        }
        val card = state.data.deck.of(state.round)
        val roles = card.entries()
        val role = roles[(state.ids.indexOf(player) + state.data.secret) % roles.size]
        val place = card.heading()
        return listOf(
            text("Helyszín: ${place.hu}", "Place: ${place.en}"),
            text("A szereped: ${role.hu}", "Your role: ${role.en}"),
        )
    }
}
