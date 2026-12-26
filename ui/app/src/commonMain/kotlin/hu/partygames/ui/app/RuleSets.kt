package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.OwnPack
import hu.partygames.core.model.RuleBundle
import hu.partygames.core.model.Shared

/**
 * The saved rule sets of a game: tap one to use it, or save what is set now under a name.
 *
 * @param key where the house rules are kept; rooms keep theirs apart from the one-phone ones.
 */
@OptIn(ExperimentalLayoutApi::class)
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
        // The party board keeps its own board among the rules.
        val title = if (game ==
            "party-board"
        ) {
            t("Mentett táblák", "Saved boards")
        } else {
            t("Mentett szabálykészletek", "Saved rule sets")
        }
        Text(title)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            saved.forEach { bundle ->
                FilterChip(
                    // Lit only while the rules are still the saved ones.
                    selected = bundle.numbers == rules.numbersOf(key) && bundle.texts == rules.textsOf(key),
                    onClick = {
                        picked = bundle
                        rules.apply(key, bundle)
                    },
                    label = { Text(bundle.name) },
                )
            }
        }
        picked?.takeIf { it in saved }?.let { bundle ->
            Row {
                TextButton(onClick = { sharing = bundle }) { Text(t("Megosztás", "Share")) }
                TextButton(onClick = {
                    controller.undo.remove(controller.library.ruleSets, bundle, bundle.name)
                }) { Text(t("Törlés", "Delete")) }
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(OwnPack.MAX_NAME) },
            label = { Text(t("Mentés ezen a néven", "Save as")) },
            singleLine = true,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
        TextButton(onClick = {
            val bundle = RuleBundle(name.trim(), game, rules.numbersOf(key), rules.textsOf(key))
            controller.library.save(bundle)
            picked = bundle
            name = ""
        }, enabled = name.isNotBlank()) { Text(t("Mentés", "Save")) }
    }
    sharing?.let { bundle -> ShareDialog(Shared(rules = bundle), language) { sharing = null } }
}
