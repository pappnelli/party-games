package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import hu.partygames.core.content.Grade
import hu.partygames.core.content.Heat
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.GameDefinition
import hu.partygames.core.engine.GameSession
import hu.partygames.core.engine.GameView
import hu.partygames.core.engine.LocalGameSession
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.ui.designsystem.FamilyColors

/** @param short one word for it, where many stand on a line. */
enum class GameFamily(val title: LocalizedText, val color: Color, val icon: String, val short: LocalizedText = title) {
    QUESTIONS(
        LocalizedText("Kérdés-pakli", "Question decks"),
        FamilyColors.questionDeck,
        "question",
        LocalizedText("Kérdések", "Questions"),
    ),
    QUICK(
        LocalizedText("Gyors és passzold", "Quick and pass"),
        FamilyColors.quick,
        "lightning",
        LocalizedText("Gyors", "Quick"),
    ),
    ROLES(
        LocalizedText("Szerep és előadás", "Roles and speeches"),
        FamilyColors.hiddenRole,
        "mask-happy",
        LocalizedText("Titkos", "Secret"),
    ),
    SCALE(LocalizedText("Skála", "Scale"), FamilyColors.writeAndVote, "gauge"),
    WRITING(
        LocalizedText("Írj és szavazz", "Write and vote"),
        FamilyColors.writeAndVote,
        "note-pencil",
        LocalizedText("Írós", "Writing"),
    ),
    DRAWING(LocalizedText("Rajzos", "Drawing"), FamilyColors.drawing, "paint-brush", LocalizedText("Rajz", "Drawing")),
    MUSIC(LocalizedText("Zenés", "Music"), FamilyColors.quick, "music-notes", LocalizedText("Zene", "Music")),
    SOCIAL(LocalizedText("Ismerkedős", "Getting to know"), FamilyColors.hiddenRole, "handshake"),
    CARDS(LocalizedText("Kártyás", "Card games"), FamilyColors.cards, "cards-three", LocalizedText("Kártya", "Cards")),
    BOARD(LocalizedText("Tábla", "Board"), FamilyColors.quick, "path"),
    COMPANION(
        LocalizedText("Kísérő fizikai lapokhoz", "Companion for real cards"),
        FamilyColors.cards,
        "clipboard-text",
        LocalizedText("Pontozó", "Scores"),
    ),
}

/** How a house rule is shown in the editor. */
data class RuleText(val label: LocalizedText, val options: Map<Int, LocalizedText> = emptyMap())

/** How hard and how daring the cards are, in every game that asks. */
internal val LevelTexts = mapOf(
    Grade.KEY to RuleText(
        LocalizedText("Nehézség", "Difficulty"),
        mapOf(
            Grade.MIXED to LocalizedText("Vegyes", "Mixed"),
            Grade.EASY to LocalizedText("Könnyű", "Easy"),
            Grade.MEDIUM to LocalizedText("Közepes", "Medium"),
            Grade.HARD to LocalizedText("Nehéz", "Hard"),
            Grade.RISING to LocalizedText("Egyre nehezebb", "Getting harder"),
        ),
    ),
    Heat.KEY to RuleText(
        LocalizedText("Merészség", "Boldness"),
        mapOf(
            Heat.AS_PARTY to LocalizedText("Alap", "Default"),
            Heat.LIGHT to LocalizedText("Könnyed", "Light"),
            Heat.PERSONAL to LocalizedText("Személyes", "Personal"),
            Heat.SPICY to LocalizedText("Pikáns", "Spicy"),
            Heat.RISING to LocalizedText("Egyre merészebb", "Getting bolder"),
        ),
    ),
)

/** Everything a game screen needs. */
class Play<A : Any, V : Any>(
    val view: V,
    /** Language of buttons and instructions on the shared screen. */
    val language: Language,
    val profile: PartyProfile,
    val thirsty: Set<PlayerId>,
    val send: (A) -> Unit,
    /** For games where some players know more than others. */
    val viewFor: (PlayerId) -> V = { view },
    /** The other languages at the table; their texts follow the main one. */
    private val others: List<Language> = emptyList(),
) {
    fun t(hu: String, en: String): String {
        val text = LocalizedText(hu, en)
        return (listOf(language) + others).map { text[it] }.distinct().joinToString(" / ")
    }
}

class GameEntry<S : Any, A : Any, V : GameView>(
    val definition: GameDefinition<S, A, V>,
    val family: GameFamily,
    val name: LocalizedText,
    val summary: LocalizedText,
    ownRuleTexts: Map<String, RuleText>,
    private val screen: @Composable (Play<A, V>) -> Unit,
) {
    /** The rules many games share come first; a game may word them its own way. */
    val ruleTexts: Map<String, RuleText> = LevelTexts + ownRuleTexts

    val id: String get() = definition.meta.id
    val minPlayers: Int get() = definition.meta.minPlayers
    val maxPlayers: Int get() = definition.meta.maxPlayers

    fun start(
        players: List<Player>,
        profile: PartyProfile,
        rules: Map<String, Int>,
        texts: Map<String, String>,
        seed: Long,
        facts: Map<PlayerId, Map<String, String>> = emptyMap(),
        teams: List<List<PlayerId>> = emptyList(),
    ): Running<A, V> {
        val session = LocalGameSession(definition, players, profile, rules, texts, seed, facts = facts, teams = teams)
        return Running(session, profile, screen)
    }
}

/** A game in progress, with its types kept together. */
class Running<A : Any, V : GameView>(
    val session: GameSession<A, V>,
    private val profile: PartyProfile,
    private val screen: @Composable (Play<A, V>) -> Unit,
) {
    val finished: Boolean get() = session.view.value.finished

    @Composable
    fun Content(language: Language, onFinished: () -> Unit) {
        val view by session.view.collectAsState()
        val thirsty by session.thirsty.collectAsState()
        if (view.finished) return
        val send = { action: A ->
            session.send(action)
            if (finished) onFinished()
        }
        val others = otherLanguages(view.players, language)
        val redraw: (() -> Unit)? = if (session.canRedraw) session::redraw else null
        CompositionLocalProvider(LocalRedraw provides redraw) {
            screen(Play(view, language, profile, thirsty, send, session::viewFor, others))
        }
    }
}
