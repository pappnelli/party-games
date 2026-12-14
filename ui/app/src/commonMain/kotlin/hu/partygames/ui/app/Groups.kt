package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import hu.partygames.core.model.SavedGroup
import hu.partygames.core.model.SavedPlayer

private const val SMALLEST_GROUP = 2

/** The names on the screen and the mood of the evening, as they would be saved under [name]. */
fun AppController.groupNow(name: String) = SavedGroup(
    name.trim(),
    drafts.filter { it.name.isNotBlank() }.map { SavedPlayer(it.name.trim(), it.language) },
    profile,
)

/** Keeps this company for another evening; a group of the same name is replaced. */
fun AppController.saveGroup(name: String) {
    val group = groupNow(name)
    if (group.name.isEmpty() || group.players.size < SMALLEST_GROUP) return
    groups.removeAll { it.name == group.name }
    groups.add(group)
}

fun AppController.useGroup(group: SavedGroup) {
    drafts.clear()
    drafts.addAll(group.players.map { PlayerDraft(it.name, it.language) })
    profile = group.profile
}

/** The saved companies: tap one to fill in its names, or save the ones written now. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Groups(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    var picked by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }

    if (controller.groups.isNotEmpty()) {
        Text(t("Mentett társaságok", "Saved groups"))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            controller.groups.forEach { group ->
                FilterChip(
                    // Lit only while the screen still shows what was saved.
                    selected = group == controller.groupNow(group.name),
                    onClick = {
                        picked = group.name
                        controller.useGroup(group)
                    },
                    label = { Text(group.name) },
                )
            }
        }
        controller.groups.firstOrNull { it.name == picked }?.let { group ->
            TextButton(onClick = { controller.groups.remove(group) }) {
                Text("${t("Törlés", "Delete")}: ${group.name}")
            }
        }
    }
    if (controller.players.size < SMALLEST_GROUP) return
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(OwnPack.MAX_NAME) },
            label = { Text(t("Társaság neve", "Group name")) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = {
            controller.saveGroup(name)
            picked = name.trim()
            name = ""
        }, enabled = name.isNotBlank()) { Text(t("Mentés", "Save")) }
    }
}
