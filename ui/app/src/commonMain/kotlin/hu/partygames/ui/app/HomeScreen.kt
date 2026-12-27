package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.ChipRow
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.HudPart
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Notice
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.RoundIconButton
import hu.partygames.ui.designsystem.SecondaryButton as PartySecondaryButton
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.SectionTitle
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.WholeWords
import hu.partygames.ui.designsystem.accentOf
import hu.partygames.ui.designsystem.gradOf

@Composable
internal fun HomeScreen(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val s = strings(language)
    val hud = listOfNotNull(
        HudPart("no sleep club", Palette.pink),
        HudPart("${controller.games.size} ${t("játék", "games")}"),
        HudPart("vip 18+", Palette.gold).takeIf { controller.adultsConfirmed },
    )
    val heading = Heading(
        subtitle = t("ma este nyitva", "open tonight"),
        tag = "party!",
        hud = hud,
        trailing = { HomeCorner(controller) },
    )
    val shelf = LocalShelf.current
    // A wide browser has the name in its sidebar, so the page can ask the question in its place.
    val wide = shelf.columns > 1
    var typed by remember { mutableStateOf("") }
    PartyScreen(if (wide) s.whatShallWePlay else s.appName.replace(' ', '\n'), heading = heading) {
        if (wide) {
            SearchField(typed, { typed = it }, controller)
            KeyHelp(controller)
        }
        EveningButtons(controller)
        PartySecondaryButton(
            t("Saját paklik és megosztás", "Own decks and sharing"),
            onClick = {
                controller.library.editing = null
                controller.goTo(Screen.DECKS)
            },
            icon = "pencil-simple",
        )
        val bad = controller.badCards.texts.size
        if (bad > 0) {
            var listed by remember { mutableStateOf(false) }
            SecondaryButton("${t("Jelzett lapok", "Marked cards")} ($bad)") { listed = true }
            if (listed) BadCardList(language) { listed = false }
        }
        if (!wide) SectionTitle(s.whatShallWePlay)
        // A search looks through every family, whichever the sidebar shows.
        val found = controller.games.filter { matches(it, typed, language) }
        if (found.isEmpty()) Notice(t("Nincs ilyen játék.", "No such game."))
        GameFamily.entries.filter {
            typed.isNotBlank() || shelf.family == null || it == shelf.family
        }.forEach { family ->
            val games = found.filter { it.family == family }
            if (games.isEmpty()) return@forEach
            FamilyHeading(family, language, games.size)
            games.chunked(shelf.columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) {
                    row.forEach { game ->
                        Box(Modifier.weight(1f)) { GameRow(game, family, language) { controller.choose(game) } }
                    }
                    repeat(shelf.columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun HomeCorner(controller: AppController) {
    val label = LocalizedText("Beállítások", "Settings")[controller.language]
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        RoundIconButton("gear", label, onClick = { controller.goTo(Screen.SETTINGS) })
        ChipRow {
            Language.entries.forEach { option ->
                Chip(option.name, { controller.chooseLanguage(option) }, selected = controller.language == option)
            }
        }
    }
}

@Composable
private fun FamilyHeading(family: GameFamily, language: Language, count: Int) {
    val type = LocalPartyType.current
    Row(
        Modifier.fillMaxWidth().padding(top = Spacing.small),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PartyIcon(family.icon, grad = gradOf(accentOf(family.color)), size = 20.dp)
        val name = type.titleM.copy(color = family.color)
        WholeWords(family.title[language], name, Modifier.weight(1f), TextAlign.Start)
        val games = LocalizedText("$count játék", plural(count, "game"))[language]
        Text(games.uppercase(), style = type.label.copy(fontSize = type.label.fontSize * 0.85f), color = Palette.tx3)
    }
}

@Composable
private fun GameRow(game: GameEntry<*, *, *>, family: GameFamily, language: Language, onClick: () -> Unit) {
    val type = LocalPartyType.current
    SectionCard(accent = family.color, onClick = onClick) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(game.name[language], style = type.titleM, color = Palette.tx)
                Text(
                    game.summary[language],
                    style = type.bodyM.copy(fontSize = type.bodyM.fontSize * 0.86f),
                    color = Palette.tx2,
                )
            }
            PartyIcon("caret-right", grad = gradOf(accentOf(family.color)), size = 18.dp)
        }
    }
}

/** The evening-wide features on the home screen. */
@Composable
internal fun EveningButtons(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    var needNames by remember { mutableStateOf(false) }

    ChipRow {
        controller.online.returnable()?.let { room ->
            Chip(
                "${t("Vissza a szobába", "Back to room")} ${room.code}",
                onClick = {
                    controller.goTo(Screen.ONLINE)
                    controller.online.comeBack()
                },
                selected = true,
                accent = Accents.pink,
                icon = "arrow-right",
            )
        }
        Chip(t("Több telefon", "Several phones"), { controller.goTo(Screen.ONLINE) }, icon = "broadcast")
        Chip(t("Buli-mix", "Party mix"), { needNames = !controller.offerMix() }, icon = "dice-five")
        Chip(t("Díjak", "Awards"), { controller.goTo(Screen.AWARDS) }, accent = Accents.gold, icon = "trophy")
        Chip(t("Szabálykártyák", "Rule cards"), { controller.goTo(Screen.CHAOS) }, icon = "spiral")
    }
    if (needNames) {
        Notice(
            t(
                "A mixhez előbb írd be a neveket: válassz egy játékot, majd lépj vissza.",
                "Enter the names first: pick any game, then come back.",
            ),
        )
    }
}
