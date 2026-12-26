package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Glow
import hu.partygames.ui.designsystem.Gradients
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.Radii
import hu.partygames.ui.designsystem.SettingGroup
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink
import hu.partygames.ui.designsystem.WholeWords
import hu.partygames.ui.designsystem.glow

private const val STEPS = 2

/** The first launch, step one: which language. Also the language page of the settings. */
@Composable
internal fun LanguageScreen(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val type = LocalPartyType.current

    PartyScreen(
        title = "",
        bottomBar = {
            BigButton(strings(language).next, onClick = {
                if (controller.onboarded) controller.back() else controller.goTo(Screen.WELCOME)
            })
        },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(top = Spacing.block * 2),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            Text(
                "Party\nGames",
                style = type.displayL.copy(fontSize = 54.sp, lineHeight = 58.sp, brush = Gradients.prism),
                textAlign = TextAlign.Center,
            )
            Text(
                "válassz nyelvet · choose a language",
                style = type.subtitle.copy(fontSize = 22.sp),
                color = Palette.blush,
            )
        }
        LanguageCard("HU", "Magyar", "a kártyák magyarul", language == Language.HU) {
            controller.chooseLanguage(Language.HU)
        }
        LanguageCard("EN", "English", "cards in English", language == Language.EN) {
            controller.chooseLanguage(Language.EN)
        }
        BodyText(
            t(
                "Később bármikor átállíthatod a Beállításokban. Játékosonként is választhatsz nyelvet.",
                "You can change it any time in Settings. Each player can have their own.",
            ),
            Modifier.fillMaxWidth(),
            TextAlign.Center,
        )
        if (!controller.onboarded) Dots(0)
    }
}

@Composable
private fun LanguageCard(code: String, name: String, note: String, selected: Boolean, onClick: () -> Unit) {
    val type = LocalPartyType.current
    val look = if (selected) {
        Modifier.glow(Palette.teal, Radii.large).background(Accents.teal.brush, Radii.large)
    } else {
        Modifier.border(1.5.dp, Palette.line2, Radii.large)
    }
    val ink = if (selected) Palette.ink else Palette.tx
    Row(
        Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = onClick).then(look)
            .heightIn(min = 84.dp).padding(horizontal = Spacing.screen, vertical = Spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.large),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(
                48.dp,
            ).border(1.dp, if (selected) Palette.ink.copy(alpha = 0.4f) else Palette.line2, Radii.small),
            contentAlignment = Alignment.Center,
        ) {
            Text(code, style = type.label, color = ink)
        }
        Column {
            Text(name, style = type.titleM.copy(fontSize = 22.sp), color = ink)
            Text(note, style = type.subtitle.copy(fontSize = 18.sp), color = if (selected) Palette.ink else Palette.tx3)
        }
    }
}

/** The first launch, step two: how much light and movement. */
@Composable
internal fun WelcomeScreen(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val type = LocalPartyType.current

    PartyScreen(
        title = "",
        bottomBar = {
            BigButton(strings(language).next, onClick = { controller.finishWelcome() })
            TextLink(t("Kihagyom", "Skip"), { controller.finishWelcome() }, icon = "caret-right")
        },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(top = Spacing.section),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier.padding(bottom = Spacing.small).size(132.dp).glow(Palette.teal, CircleShape, Glow.HINT)
                    .background(Palette.bg.copy(alpha = 0.9f), CircleShape).border(2.dp, Palette.teal, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                PartyIcon("sparkle", grad = IconGrad.TEAL, size = 62.dp)
            }
            Caption(t("2 / $STEPS · neked hogy kényelmes?", "2 / $STEPS · what suits you?"), Palette.teal)
            WholeWords(
                t("Fény és mozgás", "Light and motion"),
                type.displayM.copy(fontSize = 32.sp, color = Palette.tx),
            )
            BodyText(
                t(
                    "Az app villog, fut és robban. Ha ez sok, kapcsold le, a játék ugyanúgy működik.",
                    "The app flashes and bursts. If that is too much, turn it off; the games work the same.",
                ),
                align = TextAlign.Center,
            )
        }
        SettingGroup {
            SwitchRow(
                "sparkle",
                t("Kevesebb mozgás", "Less motion"),
                controller.reducedMotion,
                { controller.reducedMotion = it },
                t("nincs villogás és futó fény", "no flashing or running light"),
                IconGrad.PINK,
            )
            SwitchRow(
                "speaker-hifi",
                t("Hang és rezgés", "Sound and vibration"),
                controller.sound,
                { controller.sound = it },
                grad = IconGrad.VIOLET,
            )
            SwitchRow(
                "sliders-horizontal",
                t("Nagyobb betű", "Larger text"),
                controller.bigText,
                { controller.bigText = it },
            )
        }
        Dots(1)
    }
}

@Composable
private fun Dots(at: Int) {
    Row(
        Modifier.fillMaxWidth().padding(Spacing.small),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.CenterHorizontally),
    ) {
        repeat(STEPS) { step ->
            val dot = if (step == at) {
                Modifier.size(width = 28.dp, height = 8.dp).background(Accents.pink.brush, Radii.pill)
            } else {
                Modifier.size(8.dp).background(Palette.line2, CircleShape)
            }
            Box(dot)
        }
    }
}
