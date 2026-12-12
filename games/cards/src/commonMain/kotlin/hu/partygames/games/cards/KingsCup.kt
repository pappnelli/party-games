package hu.partygames.games.cards

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.GameDefinition
import hu.partygames.core.engine.GameMeta
import hu.partygames.core.engine.GameView
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSchema
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.engine.toggle
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId

/** What the app has to keep track of when a card of a rank is drawn. */
enum class CardRuleType {
    TEXT_ONLY,
    DRAWER_DRINKS,
    EVERYONE_DRINKS,
    CHOSEN_DRINK,
    LASTING_ROLE,
    NEW_RULE,
    KINGS_CUP,
    MINI_GAME,
}

/** Default wording of each rank, A first. */
val KingsCupTexts: List<LocalizedText> = listOf(
    LocalizedText(
        "Vízesés: a húzó kezdi, sorban mindenki iszik.",
        "Waterfall: the drawer starts, everyone drinks in turn.",
    ),
    LocalizedText("Te: válaszd ki, ki igyon.", "You: choose who drinks."),
    LocalizedText("Én: a húzó iszik.", "Me: the drawer drinks."),
    LocalizedText("Padló: aki utoljára érinti meg a földet, iszik.", "Floor: last to touch the floor drinks."),
    LocalizedText("Fiúk isznak.", "Guys drink."),
    LocalizedText("Lányok isznak.", "Girls drink."),
    LocalizedText("Mennyország: aki utoljára emeli fel a kezét, iszik.", "Heaven: last to raise a hand drinks."),
    LocalizedText("Ivócimbora: válassz párt, együtt isztok.", "Mate: pick a partner who drinks when you do."),
    LocalizedText("Rím: mondj egy szót, körben rímeljetek rá.", "Rhyme: say a word, go round rhyming."),
    LocalizedText("Kategória: mondj témát, körben soroljatok.", "Category: name a topic, go round."),
    LocalizedText("Hozz egy új szabályt!", "Make up a new rule!"),
    LocalizedText("Kérdésmester: aki válaszol a kérdésedre, iszik.", "Question master: whoever answers you drinks."),
    LocalizedText(
        "Tölts a királykupába! A negyedik király kiissza.",
        "Pour into the King's cup! The 4th king drinks it.",
    ),
)

data class PlayingCard(val rank: Int, val suit: Int) {
    val label: String get() = RANKS[rank - 1] + SUITS[suit]

    companion object {
        val RANKS = listOf("A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K")
        val SUITS = listOf("♠", "♥", "♦", "♣")
    }
}

object KingsCupRules {
    fun key(rank: Int) = "card.$rank"

    val defaults: List<CardRuleType> = listOf(
        CardRuleType.EVERYONE_DRINKS,
        CardRuleType.CHOSEN_DRINK,
        CardRuleType.DRAWER_DRINKS,
        CardRuleType.CHOSEN_DRINK,
        CardRuleType.CHOSEN_DRINK,
        CardRuleType.CHOSEN_DRINK,
        CardRuleType.CHOSEN_DRINK,
        CardRuleType.LASTING_ROLE,
        CardRuleType.CHOSEN_DRINK,
        CardRuleType.CHOSEN_DRINK,
        CardRuleType.NEW_RULE,
        CardRuleType.LASTING_ROLE,
        CardRuleType.KINGS_CUP,
    )
}

data class KingsCupState(
    override val players: List<Player>,
    val deck: List<PlayingCard>,
    /** Rule type of each rank, A first. */
    val types: List<CardRuleType>,
    /** The group's own wording by rank. */
    val texts: Map<Int, String>,
    val turn: Int = 0,
    val card: PlayingCard? = null,
    val selected: Set<PlayerId> = emptySet(),
    val roles: Map<Int, Player> = emptyMap(),
    val houseRules: List<String> = emptyList(),
    val kings: Int = 0,
    override val finished: Boolean = false,
) : GameView {
    val drawer: Player get() = players[turn % players.size]
    val type: CardRuleType? get() = card?.let { types[it.rank - 1] }
    val cardsLeft: Int get() = deck.size
}

sealed interface KingsCupAction {
    data object Draw : KingsCupAction
    data class Toggle(val player: PlayerId) : KingsCupAction
    data class AddRule(val text: String) : KingsCupAction
    data object Next : KingsCupAction
    data object End : KingsCupAction
}

class KingsCup : GameDefinition<KingsCupState, KingsCupAction, KingsCupState> {
    override val meta = GameMeta(id = "kings-cup", minPlayers = 2, maxPlayers = 20)

    override val rules = RuleSchema(
        KingsCupRules.defaults.mapIndexed { index, type ->
            RuleSetting.Choice(
                key = KingsCupRules.key(index + 1),
                options = CardRuleType.entries.map { it.ordinal },
                default = type.ordinal,
                allowsText = true,
            )
        },
    )

    override fun setup(context: SetupContext): KingsCupState {
        val ranks = 1..PlayingCard.RANKS.size
        val deck = ranks.flatMap { rank -> PlayingCard.SUITS.indices.map { PlayingCard(rank, it) } }
        return KingsCupState(
            players = context.players,
            deck = deck.shuffled(context.random),
            types = ranks.map { CardRuleType.entries[context.rules.number(KingsCupRules.key(it))] },
            texts = ranks.mapNotNull { rank ->
                context.rules.text(KingsCupRules.key(rank))?.let { rank to it }
            }.toMap(),
        )
    }

    override fun reduce(
        state: KingsCupState,
        action: KingsCupAction,
        context: ReduceContext,
    ): Transition<KingsCupState> {
        if (state.finished) return Transition(state)
        return when (action) {
            KingsCupAction.Draw -> Transition(draw(state))

            is KingsCupAction.Toggle -> Transition(state.copy(selected = state.selected.toggle(action.player)))

            is KingsCupAction.AddRule -> Transition(
                if (state.type == CardRuleType.NEW_RULE && action.text.isNotBlank()) {
                    state.copy(houseRules = state.houseRules + action.text.trim())
                } else {
                    state
                },
            )

            KingsCupAction.Next -> next(state)

            KingsCupAction.End -> Transition(state.copy(finished = true))
        }
    }

    private fun draw(state: KingsCupState): KingsCupState {
        val card = state.deck.firstOrNull()
        return when {
            state.card != null -> state
            card == null -> state.copy(finished = true)
            else -> reveal(state, card)
        }
    }

    private fun reveal(state: KingsCupState, card: PlayingCard): KingsCupState {
        val type = state.types[card.rank - 1]
        return state.copy(
            card = card,
            deck = state.deck.drop(1),
            roles = if (type == CardRuleType.LASTING_ROLE) state.roles + (card.rank to state.drawer) else state.roles,
            kings = if (type == CardRuleType.KINGS_CUP) state.kings + 1 else state.kings,
        )
    }

    private fun next(state: KingsCupState): Transition<KingsCupState> {
        val type = state.type ?: return Transition(state)
        val lastKing = type == CardRuleType.KINGS_CUP && state.kings >= SUITS
        val effects = when {
            lastKing -> penalties(listOf(state.drawer.id), 6)
            type == CardRuleType.DRAWER_DRINKS -> penalties(listOf(state.drawer.id), 2)
            type == CardRuleType.EVERYONE_DRINKS -> penalties(state.players.map { it.id }, 2)
            type == CardRuleType.CHOSEN_DRINK -> penalties(state.selected, 2)
            else -> emptyList()
        }
        val next = state.copy(
            card = null,
            selected = emptySet(),
            turn = state.turn + 1,
            finished = lastKing || state.deck.isEmpty(),
        )
        return Transition(next, effects)
    }

    override fun publicView(state: KingsCupState) = state

    override fun playerView(state: KingsCupState, player: PlayerId) = state

    private companion object {
        const val SUITS = 4
    }
}
