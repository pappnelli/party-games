package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import hu.partygames.core.content.Grade
import hu.partygames.core.content.Heat
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.model.Language
import hu.partygames.core.model.MixCandidate
import hu.partygames.games.online.OnlineGame
import hu.partygames.games.online.OnlineGroups
import hu.partygames.games.online.table.BoardRules
import hu.partygames.games.online.table.PhotoRules
import hu.partygames.games.online.table.QuizRules
import hu.partygames.games.online.table.ShadeRules
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.ChipRow

/** Labels of the house rules the online games have, by rule key. */
private val NetRuleLabels = mapOf(
    "rounds" to LocalizedText("Körök száma", "Number of rounds"),
    "tasks" to LocalizedText("Feladatok", "Tasks"),
    "level" to LocalizedText("Nehézség", "Difficulty"),
    Grade.KEY to LevelTexts.getValue(Grade.KEY).label,
    Heat.KEY to LevelTexts.getValue(Heat.KEY).label,
    "seconds" to LocalizedText("Idő (másodperc)", "Time (seconds)"),
    "lines" to LocalizedText("Vonalak száma", "Number of lines"),
    "team" to LocalizedText("Csapatlétszám", "Team size"),
    "ruleLength" to LocalizedText("Szabályok hossza (kör)", "Rules last (rounds)"),
    "rows" to LocalizedText("Piramis sorai", "Pyramid rows"),
    PhotoRules.EACH to LocalizedText("Kép fejenként", "Pictures each"),
    "bus" to LocalizedText("Busz hossza", "Bus length"),
    "final" to LocalizedText("Döntő a végén", "A final at the end"),
    "narrated" to LocalizedText("A telefon / TV narrál", "The phone / TV narrates"),
    "extras" to LocalizedText("Vadász és Szabadkőművesek", "Hunter and Masons"),
    "seer" to LocalizedText("Látó és orgyilkos", "Seer and assassin"),
    "mode" to LocalizedText("Feladvány", "What to say"),
    "fuse" to LocalizedText("Kanóc", "Fuse"),
    BoardRules.LENGTH to LocalizedText("A tábla hossza (mező)", "Board length (squares)"),
    BoardRules.GAMES to LocalizedText("Mini-játékok a táblán", "Mini games on the board"),
    BoardRules.BOARD to LocalizedText("Saját tábla", "Your own board"),
    "lives" to LocalizedText("Életek", "Lives"),
    "cards" to LocalizedText("Pakli", "Deck"),
    "call" to LocalizedText("Kötelező a Makaó!", "\"Makaó!\" must be called"),
    "multi" to LocalizedText("Több azonos lap egyszerre", "Equal cards together"),
    "escape" to LocalizedText("Hetesre nyolcas vagy király", "Eight or king against a seven"),
    "catch" to LocalizedText("A felejtést a többiek kapják el", "Others catch a forgotten call"),
    "revolution" to LocalizedText("Forradalom (négy egyforma)", "Revolution (four of a kind)"),
    "eightStop" to LocalizedText("A nyolcas viszi az asztalt", "An eight clears the table"),
    "equalSkips" to LocalizedText("Azonos értékre kimaradás", "An equal rank skips the next player"),
    "doubleDeck" to LocalizedText("Dupla pakli (nagy társaságnak)", "Two decks (for big groups)"),
    "laps" to LocalizedText("Körök a rajzon", "Lines per player"),
    "brave" to LocalizedText("Nevek is látszanak", "Show names"),
    "length" to LocalizedText("Pálya hossza", "Track length"),
    "questions" to LocalizedText("Kérdések száma", "Number of questions"),
    "tolerance" to LocalizedText("Megengedett eltérés", "Allowed mismatches"),
    ShadeRules.LABELS to LocalizedText("Mezőkódok (színtévesztőknek)", "Cell codes (colour blindness)"),
    QuizRules.OWN to LocalizedText("Saját kérdések", "Players write the questions"),
)

/** Settings whose numbers stand for something. */
private val NetOptionLabels = mapOf(
    "tasks" to listOf(LocalizedText("vegyes", "mixed"), LocalizedText("csak piros-zöld", "red and green only")),
    "level" to
        listOf(LocalizedText("könnyű", "easy"), LocalizedText("közepes", "medium"), LocalizedText("nehéz", "hard")),
    Grade.KEY to LevelTexts.getValue(Grade.KEY).options.values.toList(),
    Heat.KEY to LevelTexts.getValue(Heat.KEY).options.values.toList(),
    // Looked up by value: only 0, "until the next rule", needs words.
    "ruleLength" to listOf(LocalizedText("a következő szabályig", "until the next rule")),
    "mode" to listOf(LocalizedText("kategória", "category"), LocalizedText("szótag", "syllable")),
    "fuse" to
        listOf(LocalizedText("rövid", "short"), LocalizedText("közepes", "medium"), LocalizedText("hosszú", "long")),
    "cards" to listOf(
        LocalizedText("magyar", "Hungarian"),
        LocalizedText("francia", "French"),
        LocalizedText("színes", "colours"),
    ),
)

/** These hinge on players typing the same words. */
internal val LanguageSensitive =
    setOf("out-of-context", "just-one", "herd", "country-city", "doodle-duel", "telephone", "quick-sketch", "air-draw")

/** House rules of the online variants are stored apart from the single-phone ones. */
internal fun netKey(game: String) = "net:$game"

/** Usual length in minutes of the room games that are not about ten minutes long. */
private val NetMinutes = mapOf(
    "punchline" to 8, "bluff" to 12, "herd" to 8, "quiz" to 8, "bingo" to 15, "harmony" to 15, "traitors-quest" to 25,
    "traitors-law" to 35, "doodle-duel" to 15, "telephone" to 15, "thirty-one" to 12, "makao" to 15,
    "president" to 15, "duel" to 25,
)
private const val USUAL_MINUTES = 10

/** Only the rules are needed, so no deck has to be loaded. */
internal val OnlineGame.definition get() = create { emptyList() }.definition

internal fun OnlineGame.fits(players: Int) = definition.meta.let { players in it.minPlayers..it.maxPlayers }

internal fun OnlineGame.candidate() = MixCandidate(
    id,
    OnlineGroups.first { (_, games) -> games.any { it.id == id } }.first.en,
    NetMinutes[id] ?: USUAL_MINUTES,
)

/** The house rules of a game in the room. */
@Composable
internal fun RoomRules(controller: AppController, game: OnlineGame) =
    game.definition.rules.settings.filter { it.key in NetRuleLabels }
        .forEach { RuleChips(controller, game.id, it, controller.language) }

@Composable
private fun RuleChips(controller: AppController, game: String, setting: RuleSetting, language: Language) {
    val rules = controller.houseRules
    val label = NetRuleLabels[setting.key]?.get(language) ?: setting.key
    val value = rules.value(netKey(game), setting)
    if (setting.key == BoardRules.BOARD) {
        BoardEditor(rules.text(netKey(game), setting.key), language) { rules.setText(netKey(game), setting.key, it) }
        return
    }
    when (setting) {
        is RuleSetting.Toggle -> Chip(
            label,
            onClick = { rules.set(netKey(game), setting.key, if (value != 0) 0 else 1) },
            selected = value != 0,
            icon = if (value != 0) "check" else null,
        )

        is RuleSetting.Choice -> {
            Caption(label)
            ChipRow {
                setting.options.forEach { option ->
                    Chip(
                        NetOptionLabels[setting.key]?.getOrNull(option)?.get(language) ?: "$option",
                        onClick = { rules.set(netKey(game), setting.key, option) },
                        selected = value == option,
                    )
                }
            }
        }
    }
}
