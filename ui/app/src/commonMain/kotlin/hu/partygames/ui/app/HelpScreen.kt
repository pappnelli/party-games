package hu.partygames.ui.app

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import hu.partygames.core.content.LocalizedText
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.SettingGroup
import hu.partygames.ui.designsystem.SettingRow

private enum class HelpPart { NONE, RULES, QUESTIONS }

private val Questions = listOf(
    LocalizedText("Hogy játszunk több telefonon?", "How do we play on several phones?") to LocalizedText(
        "A Buli fülön nyiss szobát. A többiek a telefonjuk kamerájával beolvassák a QR-kódot, beírják a nevüket, " +
            "és felkerülnek a listádra. App nem kell hozzá.",
        "Open a room on the Party tab. The others scan the QR code with their phone's camera, type their name and " +
            "appear on your list. They need no app.",
    ),
    LocalizedText("Hogy lesz tévén is?", "How do we use a TV?") to LocalizedText(
        "A tévé vagy a gép böngészőjében nyisd meg: $CLOUD_SERVER/tv, és írd be a szoba kódját. Ha még nincs szoba, " +
            "ott is nyithatsz egyet, és a telefonok a tévéről olvassák be a kódot.",
        "In the browser of the TV or a computer open $CLOUD_SERVER/tv and type the code of the room. Without a room " +
            "you can open one there, and the phones scan the code from the TV.",
    ),
    LocalizedText("Mi a kétnyelvű mód?", "What is bilingual mode?") to LocalizedText(
        "Ha a játékosok nyelve eltér, a közös kártyák magyarul és angolul is megjelennek.",
        "When players use different languages, shared cards show in both Hungarian and English.",
    ),
)

/** Help, the rules in short, and what the app is made of. */
@Composable
internal fun HelpScreen(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val platform = LocalPlatform.current
    var open by remember { mutableStateOf(HelpPart.NONE) }
    fun flip(part: HelpPart) {
        open = if (open == part) HelpPart.NONE else part
    }

    PartyScreen(
        title = t("Súgó", "Help"),
        heading = Heading(
            subtitle = t("és névjegy", "and about"),
            onBack = { controller.back() },
            backLabel = strings(language).back,
        ),
    ) {
        SettingGroup {
            SettingRow(
                "clipboard-text",
                t("Játékszabályok", "Game rules"),
                t("${controller.games.size} játék röviden", "all ${controller.games.size} games in short"),
                onClick = { flip(HelpPart.RULES) },
            )
            SettingRow(
                "question",
                t("Gyakori kérdések", "Common questions"),
                t("több telefon, tévé, kétnyelvű mód", "several phones, TV, bilingual mode"),
                onClick = { flip(HelpPart.QUESTIONS) },
            )
            SettingRow(
                "megaphone",
                t("Hiba bejelentése", "Report a problem"),
                t("megosztás egy üzenetküldővel", "share it with a messenger"),
                onClick = { platform.shareText(t("Party Games, hiba: ", "Party Games, problem: ")) },
            )
        }
        when (open) {
            HelpPart.RULES -> controller.games.forEach { HelpCard(it.name[language], it.summary[language]) }

            HelpPart.QUESTIONS -> Questions.forEach { (question, answer) ->
                HelpCard(question[language], answer[language])
            }

            HelpPart.NONE -> About(language)
        }
    }
}

@Composable
private fun HelpCard(title: String, body: String) {
    SectionCard {
        Text(title, style = LocalPartyType.current.titleM, color = Palette.tx)
        BodyText(body)
    }
}

@Composable
private fun About(language: hu.partygames.core.model.Language) {
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    HelpCard(
        t("Felelős buli", "Party responsibly"),
        t(
            "Az ivós mód csak felnőtteknek szól. Passzolni mindig lehet, és minden játék alkohol nélkül is megy. " +
                "Igyatok vizet is.",
            "Drinking mode is for adults only. You can always pass, and every game works without alcohol. " +
                "Drink water too.",
        ),
    )
    Caption(t("licencek", "licences"))
    SectionCard {
        BodyText(
            t("Ikonok: ", "Icons: ") + "Phosphor Icons (MIT). " + t("Betűk: ", "Fonts: ") +
                "Outfit, Playfair Display (SIL Open Font License).",
        )
    }
    Caption(t("adatok", "your data"))
    SectionCard {
        BodyText(
            t(
                "A játékosnevek és a saját paklik ezen a készüléken vannak. Online szobában a nevek és amit a " +
                    "játékban beírtok, a szoba szerverére kerül.",
                "Player names and own decks stay on this device. In an online room, names and what you type in the " +
                    "game go to the room server.",
            ),
        )
    }
}
