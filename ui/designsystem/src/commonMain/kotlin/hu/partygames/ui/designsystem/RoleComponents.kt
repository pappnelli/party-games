package hu.partygames.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The words a secret is picked from, two to a row; [picked] is lit. */
@Composable
fun WordGrid(words: List<String>, picked: Int? = null) {
    val style = LocalPartyType.current.bodyL.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    val accent = sceneAccent
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        words.withIndex().chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                pair.forEach { (index, word) ->
                    val lit = index == picked
                    val look = if (lit) {
                        Modifier.glow(accent.glow, Radii.field, Glow.HINT).sky(accent, Radii.field)
                    } else {
                        Modifier.glass(Radii.field)
                    }
                    Column(
                        Modifier.weight(1f).semantics { selected = lit }.then(look).heightIn(min = 44.dp)
                            .padding(horizontal = Spacing.medium, vertical = Spacing.small),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(word, style = style, color = if (lit) Palette.ink else Palette.tx)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** A name to vote for, or with no [onClick] one line of a list of who was who. */
@Composable
fun VoteRow(name: String, small: String? = null, icon: String = "user", onClick: (() -> Unit)? = null) {
    val type = LocalPartyType.current
    val click = if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick)
    Row(
        Modifier.fillMaxWidth().glass(Radii.medium).clip(Radii.medium).then(click)
            .heightIn(min = 60.dp).padding(horizontal = Spacing.large, vertical = Spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PartyIcon(icon, grad = IconGrad.VIOLET, size = 22.dp)
        Column(Modifier.weight(1f)) {
            Text(name, style = type.bodyL.copy(fontWeight = FontWeight.SemiBold), color = Palette.tx)
            small?.let { Text(it, style = type.bodyM, color = Palette.tx3) }
        }
    }
}

/** Something that must not be missed before going on. */
@Composable
fun WarnRow(text: String, icon: String = "warning") {
    Row(
        Modifier.fillMaxWidth().glass(Radii.field, Palette.gold)
            .padding(horizontal = 14.dp, vertical = Spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PartyIcon(icon, grad = IconGrad.YELLOW, size = 20.dp)
        val style = LocalPartyType.current.bodyM.copy(fontWeight = FontWeight.SemiBold)
        Text(text, style = style, color = Palette.tx)
    }
}

/** A sign with a few loud words under it: what happens now. */
@Composable
fun Shout(icon: String, title: String, accent: Accent = Accents.violet, grad: IconGrad = IconGrad.VIOLET) {
    Column(
        Modifier.fillMaxWidth().padding(top = Spacing.large),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        PartyIcon(icon, grad = grad, size = 64.dp, glow = true)
        val style = LocalPartyType.current.displayL.copy(
            fontSize = 46.sp,
            lineHeight = 50.sp,
            color = Palette.tx,
        ).lit(accent.glow)
        WholeWords(title, style)
    }
}
