package hu.partygames.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.Gradients
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.Radii
import hu.partygames.ui.designsystem.SecondaryButton as OutlineButton
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.accentOf
import hu.partygames.ui.designsystem.gradOf

/** The wide browser's list of game families. It waits while a game is running, so nothing is lost by a stray click. */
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
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        Text("PARTY GAMES", style = LocalPartyType.current.titleL.copy(brush = Gradients.title))
        Caption(t("böngésző · ma este nyitva", "browser · open tonight"))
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
        if (free) {
            OutlineButton(t("Online szoba", "Online room"), { controller.goTo(Screen.ONLINE) }, icon = "broadcast")
        }
    }
}

@Composable
private fun Entry(name: String, icon: String, grad: IconGrad, count: String, on: Boolean, onClick: (() -> Unit)?) {
    val click = if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick)
    val fill = if (on) Palette.teal.copy(alpha = 0.12f) else Color.Transparent
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).background(fill, Radii.field)
            .border(1.dp, if (on) Palette.teal else Color.Transparent, Radii.field)
            .then(click).padding(horizontal = Spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PartyIcon(icon, grad = grad, size = 20.dp)
        Text(
            name,
            Modifier.weight(1f),
            style = LocalPartyType.current.bodyM,
            color = if (onClick == null) Palette.tx3 else Palette.tx,
        )
        Caption(count)
    }
}
