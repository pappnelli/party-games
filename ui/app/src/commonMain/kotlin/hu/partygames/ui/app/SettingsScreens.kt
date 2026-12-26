package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.model.ProfilePreset
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.PartySwitch
import hu.partygames.ui.designsystem.SettingGroup
import hu.partygames.ui.designsystem.SettingRow

/** A setting that is on or off: the row and the switch do the same. */
@Composable
internal fun SwitchRow(
    icon: String,
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    note: String? = null,
    grad: IconGrad = IconGrad.TEAL,
) {
    SettingRow(icon, title, note, grad, onClick = { onChange(!checked) }) { PartySwitch(checked, onChange) }
}

/** A setting with a value at the right; tapping the row changes it or opens its page. */
@Composable
private fun ValueRow(icon: String, title: String, note: String, value: String, grad: IconGrad, onClick: () -> Unit) {
    SettingRow(icon, title, note, grad, onClick = onClick) { Caption(value) }
}

/** What holds for the whole app. */
@Composable
internal fun SettingsScreen(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]

    PartyScreen(
        title = t("Beállítások", "Settings"),
        heading = Heading(
            subtitle = t("az app egészére", "for the whole app"),
            tag = "setup",
            onBack = { controller.back() },
            backLabel = strings(language).back,
        ),
    ) {
        LanguageSettings(controller)
        MotionSettings(controller)
        PartySettings(controller)
        Caption(t("egyéb", "more"))
        SettingGroup {
            SettingRow(
                "question",
                t("Súgó és névjegy", "Help and about"),
                t("szabályok, licencek, adatkezelés", "rules, licences, your data"),
                onClick = { controller.goTo(Screen.HELP) },
            )
            SettingRow(
                "arrows-clockwise",
                t("Bemutató újra", "Show the introduction"),
                t("az első indítás lépései", "the first-launch steps"),
                onClick = { controller.firstRun() },
            )
        }
    }
}

@Composable
private fun LanguageSettings(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    Caption(t("nyelv és szöveg", "language and text"))
    SettingGroup {
        ValueRow(
            "translate",
            t("Nyelv", "Language"),
            t("a felület és a kártyák nyelve", "of the app and the cards"),
            if (language == Language.HU) "Magyar" else "English",
            IconGrad.TEAL,
        ) { controller.goTo(Screen.LANGUAGE) }
        SwitchRow(
            "chat-circle-dots",
            t("Kétnyelvű kártyák", "Bilingual cards"),
            controller.bilingual,
            { controller.bilingual = it },
            t("vegyes társaságban a másik nyelv is látszik", "a mixed group sees both languages"),
        )
        SwitchRow(
            "sliders-horizontal",
            t("Nagyobb betű", "Larger text"),
            controller.bigText,
            { controller.bigText = it },
            t("minden szöveg egy fokozattal nagyobb", "every text one step larger"),
        )
    }
}

@Composable
private fun MotionSettings(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val system = LocalPlatform.current.systemReducedMotion
    Caption(t("mozgás és fény", "motion and light"))
    SettingGroup {
        SwitchRow(
            "sparkle",
            t("Kevesebb mozgás", "Less motion"),
            controller.reducedMotion || system,
            { controller.reducedMotion = it },
            if (system) {
                t("a készülék beállítása is kéri", "your device asks for it too")
            } else {
                t("leállítja a villogást és a futó fényt", "stops the flashing and the running light")
            },
            IconGrad.PINK,
        )
        SwitchRow(
            "lightning",
            t("Alacsony teljesítmény", "Low power"),
            controller.lowPower,
            { controller.lowPower = it },
            t("lágy fények nélkül, kíméli az akkut", "no soft lights, easier on the battery"),
            IconGrad.ORANGE,
        )
        SwitchRow(
            "speaker-hifi",
            t("Hang és rezgés", "Sound and vibration"),
            controller.sound,
            { controller.sound = it },
            t("ketyegés, BUMM, rezgés", "ticking, BOOM, vibration"),
            IconGrad.VIOLET,
        )
    }
}

@Composable
private fun PartySettings(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val presets = ProfilePreset.entries
    val preset = presets.indexOfFirst { it.profile == controller.profile }
    Caption(t("buli", "party"))
    SettingGroup {
        ValueRow(
            "beer-stein",
            t("Alap hangulat", "Mood"),
            t("koppints a következőhöz", "tap for the next one"),
            presets.getOrNull(preset)?.let { strings(language).presets.getValue(it) } ?: t("egyéni", "custom"),
            IconGrad.YELLOW,
        ) { controller.profile = presets[(preset + 1) % presets.size].profile }
        SwitchRow(
            "drop",
            t("Víz-emlékeztető", "Water reminder"),
            controller.waterReminder,
            { controller.waterReminder = it },
            t("szól, ha valaki sokat ivott", "speaks up after many sips"),
        )
        ValueRow(
            "users-three",
            t("Mentett társaságok", "Saved groups"),
            t("a játékosok képernyőjén", "on the players screen"),
            "${controller.groups.size}",
            IconGrad.GREEN,
        ) { controller.goTo(Screen.PARTY) }
    }
    BodyText(t("A kártyák vadságát a játékosok képernyőjén is átállíthatod.", "Wildness is set with the players too."))
}
