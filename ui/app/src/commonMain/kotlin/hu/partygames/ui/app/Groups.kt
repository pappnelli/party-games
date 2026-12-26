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

/** The names on the screen and the ways of the evening, as they would be saved under [name]. */
fun AppController.groupNow(name: String) = SavedGroup(
    name.trim(),
    drafts.filter { it.name.isNotBlank() }.map { SavedPlayer(it.name.trim(), it.language) },
    profile,
    houseRules.allNumbers(),
    houseRules.allTexts(),
    library.packs.filterNot { it.on }.map { it.id },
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
    useWays(group)
}

/** Puts the company on this phone for playing over several phones; who has an own phone can be taken off. */
fun AppController.seatGroup(group: SavedGroup) {
    online.seats.clear()
    online.seats.addAll(group.players.map { PlayerDraft(it.name, it.language) })
    useWays(group)
}

/** What the company likes, apart from who is in it. */
private fun AppController.useWays(group: SavedGroup) {
    profile = group.profile
    group.houseRules?.let { houseRules.load(it, group.houseTexts.orEmpty()) }
    val off = group.packsOff ?: return
    library.packs.toList().forEach { library.update(it.copy(on = it.id !in off)) }
}

/** Whether the screen still shows what was saved. */
private fun AppController.shows(group: SavedGroup): Boolean {
    val now = groupNow(group.name)
    // What an older group did not keep, and packs deleted since, do not count.
    val saved = group.copy(
        houseRules = group.houseRules ?: now.houseRules,
        houseTexts = group.houseTexts ?: now.houseTexts,
        packsOff = group.packsOff?.filter { library.pack(it) != null } ?: now.packsOff,
    )
    return saved == now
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
                    selected = controller.shows(group),
                    onClick = {
                        picked = group.name
                        controller.useGroup(group)
                    },
                    label = { Text(group.name) },
                )
            }
        }
        controller.groups.firstOrNull { it.name == picked }?.let { group ->
            TextButton(onClick = { controller.undo.remove(controller.groups, group, group.name) }) {
                Text("${t("Törlés", "Delete")}: ${group.name}")
            }
        }
    }
    if (controller.players.size < SMALLEST_GROUP) return
    Note(
        t(
            "Mentődik a névsor, a hangulat, a házi szabályok és a bekapcsolt saját paklik.",
            "Saved: names, mood, house rules and which own packs are on.",
        ),
    )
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

/** The saved companies on the screen for joining a room. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GroupSeats(controller: AppController) {
    if (controller.groups.isEmpty()) return
    Text(LocalizedText("Mentett társaság erre a telefonra", "A saved group on this phone")[controller.language])
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        controller.groups.forEach { group ->
            val seated = controller.online.seats.map { it.name } == group.players.map { it.name }
            FilterChip(selected = seated, onClick = { controller.seatGroup(group) }, label = { Text(group.name) })
        }
    }
}
