package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.OwnPack
import hu.partygames.core.model.RuleBundle
import hu.partygames.core.model.Shared
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.ChipRow
import hu.partygames.ui.designsystem.Field
import hu.partygames.ui.designsystem.LinkRow
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyDialog
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink

/** The line that opens the saved rule sets of a game, on a sheet of their own. */
@Composable
internal fun SavedRules(controller: AppController, game: String, key: String) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    var open by remember(game) { mutableStateOf(false) }
    val title = if (game ==
        "party-board"
    ) {
        t("Mentett táblák", "Saved boards")
    } else {
        t("Mentett szabályok", "Saved rules")
    }
    val current = controller.library.ruleSets.firstOrNull {
        it.game == game && controller.houseRules.matches(key, it)
    }
    LinkRow(title, { open = true }, current?.name.orEmpty())
    if (!open) return
    PartyDialog(onDismiss = { open = false }, title = title) {
        RuleSets(controller, game, key)
        TextLink(strings(language).defaults, { controller.houseRules.reset(key) }, icon = "arrow-counter-clockwise")
        BigButton(t("Kész", "Done"), onClick = { open = false })
    }
}

/**
 * The saved rule sets of a game: tap one to use it, or save what is set now under a name.
 *
 * @param key where the house rules are kept; rooms keep theirs apart from the one-phone ones.
 */
@Composable
internal fun RuleSets(controller: AppController, game: String, key: String) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val saved = controller.library.ruleSets.filter { it.game == game }
    var picked by remember(game) { mutableStateOf<RuleBundle?>(null) }
    var name by remember(game) { mutableStateOf("") }
    var sharing by remember(game) { mutableStateOf<RuleBundle?>(null) }
    val rules = controller.houseRules

    if (saved.isNotEmpty()) {
        ChipRow {
            saved.forEach { bundle ->
                Chip(
                    bundle.name,
                    onClick = {
                        picked = bundle
                        rules.apply(key, bundle)
                    },
                    // Lit only while the rules are still the saved ones.
                    selected = rules.matches(key, bundle),
                )
            }
        }
        picked?.takeIf { it in saved }?.let { bundle ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.screen)) {
                TextLink(t("Megosztás", "Share"), { sharing = bundle }, icon = "share-network")
                TextLink(
                    t("Törlés", "Delete"),
                    { controller.undo.remove(controller.library.ruleSets, bundle, bundle.name) },
                    color = Palette.err,
                    icon = "trash",
                )
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Field(
            value = name,
            onChange = { name = it.take(OwnPack.MAX_NAME) },
            modifier = Modifier.weight(1f),
            placeholder = t("Mentés ezen a néven", "Save as"),
        )
        Chip(
            t("Mentés", "Save"),
            onClick = {
                val bundle = rules.bundle(name.trim(), game, key)
                controller.library.save(bundle)
                picked = bundle
                name = ""
            },
            enabled = name.isNotBlank(),
        )
    }
    sharing?.let { bundle -> ShareDialog(Shared(rules = bundle), language) { sharing = null } }
}
