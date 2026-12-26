package hu.partygames.ui.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.core.model.ProfilePreset
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.ChipRow
import hu.partygames.ui.designsystem.EmptyState
import hu.partygames.ui.designsystem.Field
import hu.partygames.ui.designsystem.Heading
import hu.partygames.ui.designsystem.HudPart
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Notice
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.PartyScreen
import hu.partygames.ui.designsystem.RoundIconButton
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.SectionTitle
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink
import hu.partygames.ui.designsystem.ToggleCard

private const val MAX_PLAYERS = 20

@Composable
internal fun PartySetupScreen(controller: AppController) {
    val s = strings(controller.language)
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val game = controller.game
    var tooFew by remember { mutableStateOf(false) }
    if (tooFew && controller.players.size < game.minPlayers) {
        FewPlayersScreen(controller) { tooFew = false }
        return
    }
    val mixed = controller.drafts.map { it.language }.distinct().size > 1
    val hud = listOfNotNull(
        HudPart("${controller.players.size} ${t("játékos", "players")}", Palette.pink),
        HudPart("${game.minPlayers}–${game.maxPlayers}"),
        HudPart(t("vegyes nyelv", "mixed languages"), Palette.teal).takeIf { mixed },
    )
    PartyScreen(
        title = s.players,
        heading = Heading(
            subtitle = t("ki van ma itt?", "who is here tonight?"),
            tag = "crew",
            onBack = { controller.back() },
            backLabel = s.back,
            hud = hud,
        ),
        bottomBar = {
            if (!controller.enoughPlayers) {
                val few = controller.players.size < game.minPlayers
                Box(if (few) Modifier.clickable { tooFew = true } else Modifier) {
                    Notice("${game.name[language]}. ${s.needPlayers}: ${game.minPlayers}–${game.maxPlayers}")
                }
            }
            BigButton(s.next, onClick = { controller.goTo(Screen.GAME_SETUP) }, enabled = controller.enoughPlayers)
            TextLink(s.back, onClick = { controller.back() }, icon = "caret-left")
        },
    ) {
        var fingers by remember { mutableStateOf(false) }
        SecondaryButton(t("Ujjas sorsoló: ki kezd, ki kivel?", "Finger draw: who starts, who teams up?")) {
            fingers = true
        }
        if (fingers) FingerPicker(controller.language) { fingers = false }
        PlayerRows(controller)
        Groups(controller)
        if (mixed) {
            ToggleCard(
                t("Kétnyelvű közös képernyő", "Bilingual shared screen"),
                controller.bilingual,
                { controller.bilingual = it },
                t("A közös szöveg magyarul és angolul is látszik.", "Shared text shows in both languages."),
            )
        }
        Mood(controller)
    }
}

@Composable
private fun PlayerRows(controller: AppController) {
    val s = strings(controller.language)
    controller.drafts.forEachIndexed { index, draft ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            Field(
                value = draft.name,
                onChange = { controller.drafts[index] = draft.copy(name = it.take(20)) },
                modifier = Modifier.weight(1f),
                placeholder = "${s.playerName} ${index + 1}…",
                keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            )
            Chip(
                draft.language.name,
                onClick = {
                    val other = if (draft.language == Language.HU) Language.EN else Language.HU
                    controller.drafts[index] = draft.copy(language = other)
                },
                selected = draft.language != controller.language,
            )
            RoundIconButton(
                "x",
                LocalizedText("Törlés", "Remove")[controller.language],
                onClick = {
                    controller.undo.remove(controller.drafts, draft, draft.name.ifBlank { "${index + 1}." })
                },
                enabled = controller.drafts.size > 2,
                grad = IconGrad.VIOLET,
            )
        }
    }
    if (controller.drafts.size < MAX_PLAYERS) {
        TextLink(
            s.addPlayer,
            onClick = { controller.drafts.add(PlayerDraft(language = controller.language)) },
            icon = "user-plus",
        )
    }
}

/** What the evening is about: ready-made moods, or each of the three levels by itself. */
@Composable
private fun Mood(controller: AppController) {
    val s = strings(controller.language)
    SectionTitle(s.tonight)
    ChipRow {
        ProfilePreset.entries.forEach { preset ->
            Chip(
                s.presets.getValue(preset),
                onClick = { controller.profile = preset.profile },
                selected = controller.profile == preset.profile,
                accent = Accents.pink,
            )
        }
    }
    SectionCard {
        val profile = controller.profile
        LevelPicker("beer-stein", s.drinking, s.drinkingLevels, profile.drinking) {
            controller.profile = profile.copy(drinking = it)
        }
        LevelPicker("handshake", s.intimacy, s.intimacyLevels, profile.intimacy) {
            controller.profile = profile.copy(intimacy = it)
        }
        LevelPicker("fire", s.spice, s.spiceLevels, profile.spice) {
            controller.profile = profile.copy(spice = it)
        }
    }
}

@Composable
private fun LevelPicker(icon: String, title: String, levels: List<String>, value: Int, onChange: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small), verticalAlignment = Alignment.CenterVertically) {
        PartyIcon(icon, grad = IconGrad.ORANGE, size = 20.dp)
        Text(title, style = LocalPartyType.current.titleM, color = Palette.tx)
    }
    ChipRow {
        levels.forEachIndexed { level, name -> Chip(name, { onChange(level) }, selected = value == level) }
    }
}

/** The chosen game needs more people than are written down. */
@Composable
private fun FewPlayersScreen(controller: AppController, onClose: () -> Unit) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val game = controller.game
    val named = controller.players.map { it.name }
    val missing = game.minPlayers - named.size
    // People who were here on another evening can be taken back with a tap.
    val others = controller.groups.flatMap { it.players }.distinctBy { it.name }.filterNot { it.name in named }
    PartyScreen(
        title = game.name[language],
        heading = Heading(
            subtitle = t("játékosok", "players"),
            tag = "more!",
            code = "${named.size}/${game.minPlayers}",
            onBack = onClose,
            backLabel = strings(language).back,
        ),
        bottomBar = {
            BigButton(
                strings(language).addPlayer,
                onClick = {
                    if (controller.drafts.none { it.name.isBlank() }) {
                        controller.drafts.add(PlayerDraft(language = language))
                    }
                    onClose()
                },
                accent = Accents.teal,
                icon = "user-plus",
            )
            TextLink(t("Másik játék", "Another game"), { controller.goTo(Screen.HOME) }, icon = "shuffle")
        },
    ) {
        EmptyState(
            "users-three",
            t("Még $missing játékos kell", "$missing more needed"),
            t(
                "Ehhez legalább ${game.minPlayers} ember kell. Most ${named.size} név van a listán.",
                "This needs at least ${game.minPlayers} people. ${named.size} are listed now.",
            ),
            Accents.violet,
        )
        ChipRow {
            named.forEach { Chip(it, onClick = null, selected = true) }
            others.forEach { other ->
                Chip(other.name, onClick = {
                    val blank = controller.drafts.indexOfFirst { it.name.isBlank() }
                    val draft = PlayerDraft(other.name, other.language)
                    if (blank < 0) controller.drafts.add(draft) else controller.drafts[blank] = draft
                })
            }
        }
    }
}
