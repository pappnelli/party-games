package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.Radii
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.accentOf
import hu.partygames.ui.designsystem.chosen
import hu.partygames.ui.designsystem.gradOf

/** The pages that belong to the party itself. */
private val PartyPages = setOf(
    Screen.PARTY,
    Screen.AWARDS,
    Screen.NEXT,
    Screen.MIX,
    Screen.ABOUT,
    Screen.DECKS,
    Screen.CHAOS,
    Screen.PAST,
)

/** The wide browser's list: the party, then the game families. */
@Composable
internal fun Sidebar(controller: AppController, shelf: MutableState<GameFamily?>) {
    val language = controller.language
    fun t(hu: String, en: String) = LocalizedText(hu, en)[language]
    val free = controller.screen != Screen.PLAYING
    fun open(family: GameFamily?) {
        shelf.value = family
        controller.goTo(Screen.HOME)
    }
    val home = controller.screen == Screen.HOME

    Column(
        Modifier.width(280.dp).fillMaxHeight().background(Palette.deep).verticalScroll(rememberScrollState())
            .padding(Spacing.large),
    ) {
        Text("Party Games", style = LocalPartyType.current.displayM, color = Palette.tx)
        Caption(controller.headline())
        Spacer(Modifier.height(Spacing.medium))
        val people = controller.company.size
        Entry(
            t("Buli", "Party"),
            "confetti",
            IconGrad.PINK,
            if (people > 0) "$people" else "",
            controller.screen in PartyPages,
            { controller.openEvening() }.takeIf { free },
        )
        Entry(
            t("Szoba", "Room"),
            "broadcast",
            IconGrad.PINK,
            "",
            controller.screen == Screen.ONLINE,
            { controller.openRoom() }.takeIf { free },
        )
        Spacer(Modifier.height(Spacing.medium))
        Entry(
            t("Összes játék", "All games"),
            "house",
            IconGrad.TEAL,
            "${controller.games.size}",
            home && shelf.value == null,
            { open(null) }.takeIf { free },
        )
        GameFamily.entries.forEach { family ->
            Entry(
                family.title[language],
                family.icon,
                gradOf(accentOf(family.color)),
                "${controller.games.count { it.family == family }}",
                home && shelf.value == family,
                { open(family) }.takeIf { free },
            )
        }
    }
}

@Composable
private fun Entry(name: String, icon: String, grad: IconGrad, count: String, on: Boolean, onClick: (() -> Unit)?) {
    val click = if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick)
    val fill = if (on) Modifier.chosen(Radii.field) else Modifier
    val ink = when {
        on -> Palette.ink
        onClick == null -> Palette.tx3
        else -> Palette.tx
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 46.dp).then(fill)
            .then(click).padding(horizontal = Spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PartyIcon(icon, grad = if (on) IconGrad.INK else grad, size = 20.dp)
        Text(
            name,
            Modifier.weight(1f),
            style = LocalPartyType.current.bodyM.copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal),
            color = ink,
        )
        Text(count, style = LocalPartyType.current.label, color = if (on) ink else Palette.tx2)
    }
}
