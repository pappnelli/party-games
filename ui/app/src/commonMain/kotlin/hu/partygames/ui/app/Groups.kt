package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.OwnPack
import hu.partygames.core.model.SavedGroup
import hu.partygames.core.model.SavedPlayer
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Chip
import hu.partygames.ui.designsystem.ChipRow
import hu.partygames.ui.designsystem.Field
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.SecondaryButton as PartySecondaryButton
import hu.partygames.ui.designsystem.SectionTitle
import hu.partygames.ui.designsystem.TextLink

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
@Composable
internal fun Groups(controller: AppController) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    var picked by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }

    if (controller.groups.isNotEmpty()) {
        SectionTitle(t("Mentett társaságok", "Saved groups"))
        ChipRow {
            controller.groups.forEach { group ->
                Chip(
                    group.name,
                    onClick = {
                        picked = group.name
                        controller.useGroup(group)
                    },
                    selected = controller.shows(group),
                )
            }
        }
        controller.groups.firstOrNull { it.name == picked }?.let { group ->
            TextLink(
                "${t("Törlés", "Delete")}: ${group.name}",
                { controller.undo.remove(controller.groups, group, group.name) },
                color = Palette.err,
                icon = "trash",
            )
        }
    }
    if (controller.players.size < SMALLEST_GROUP) return
    BodyText(
        t(
            "Mentődik a névsor, a hangulat, a házi szabályok és a bekapcsolt saját paklik.",
            "Saved: names, mood, house rules and which own packs are on.",
        ),
    )
    Field(name, { name = it.take(OwnPack.MAX_NAME) }, label = t("Társaság neve", "Group name"))
    PartySecondaryButton(
        t("Mentés", "Save"),
        onClick = {
            controller.saveGroup(name)
            picked = name.trim()
            name = ""
        },
        enabled = name.isNotBlank(),
        icon = "floppy-disk",
    )
}

/** The saved companies on the screen for joining a room. */
@Composable
internal fun GroupSeats(controller: AppController) {
    if (controller.groups.isEmpty()) return
    Caption(LocalizedText("Mentett társaság erre a telefonra", "A saved group on this phone")[controller.language])
    ChipRow {
        controller.groups.forEach { group ->
            val seated = controller.online.seats.map { it.name } == group.players.map { it.name }
            Chip(group.name, onClick = { controller.seatGroup(group) }, selected = seated)
        }
    }
}
