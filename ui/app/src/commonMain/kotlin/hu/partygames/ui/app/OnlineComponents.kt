package hu.partygames.ui.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Language
import hu.partygames.ui.designsystem.BodyText
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.FixedLetters
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.Radii
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.SectionTitle
import hu.partygames.ui.designsystem.Spacing
import io.github.alexzhirkevich.qrose.options.QrBrush
import io.github.alexzhirkevich.qrose.options.solid
import io.github.alexzhirkevich.qrose.rememberQrCodePainter

private val AvatarColours =
    listOf(Palette.pink, Palette.teal, Palette.green, Palette.yellow, Palette.violet, Palette.orange, Palette.blue)

/** Something went wrong: red, with the reason in words. */
@Composable
internal fun ErrorCard(text: String) {
    Row(
        Modifier.fillMaxWidth().background(Palette.err.copy(alpha = 0.1f), Radii.field)
            .border(1.dp, Palette.err.copy(alpha = 0.6f), Radii.field).padding(Spacing.large),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PartyIcon("warning", grad = IconGrad.ORANGE, size = 20.dp)
        Text(text, style = LocalPartyType.current.bodyM, color = Palette.err)
    }
}

/** The line to the server broke; the client keeps trying on its own. */
@Composable
internal fun OfflineCard(title: String, body: String) {
    SectionCard(accent = Palette.err) {
        PartyIcon("globe-simple", grad = IconGrad.ORANGE, size = 40.dp)
        SectionTitle(title)
        BodyText(body)
    }
}

/** A player of the room: a coloured badge with their initials, their name and what is known about them. */
@Composable
internal fun MemberRow(seat: Int, name: String, note: String, here: Boolean, icon: String?) {
    val type = LocalPartyType.current
    Row(
        Modifier.fillMaxWidth().background(Palette.shine.copy(alpha = 0.04f), Radii.field)
            .border(1.dp, if (here) Palette.teal else Palette.line2, Radii.field).padding(Spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).background(AvatarColours[seat % AvatarColours.size], CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            FixedLetters { Text(name.take(2).uppercase(), style = type.label, color = Palette.ink) }
        }
        Column(Modifier.weight(1f)) {
            Text(name, style = type.titleM, color = Palette.tx)
            Caption(note)
        }
        icon?.let { PartyIcon(it, grad = IconGrad.TEAL, size = 20.dp) }
    }
}

/** The room code, one box a letter, typed into a single hidden field. */
@Composable
internal fun CodeBoxes(value: String, length: Int, label: String, onChange: (String) -> Unit) {
    Caption(label)
    BasicTextField(
        value = value,
        onValueChange = { onChange(it.trim().uppercase().take(length)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
        decorationBox = { field ->
            Box {
                // The field itself has to be laid out, or typed letters never reach it; the boxes show them.
                Box(Modifier.matchParentSize().alpha(0f)) { field() }
                LetterBoxes(value, length)
            }
        },
    )
}

@Composable
private fun LetterBoxes(value: String, length: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
        for (index in 0 until length) {
            val edge = if (index == value.length) Palette.teal else Palette.fieldLine
            Box(
                Modifier.weight(1f).height(72.dp).background(Palette.fieldFill, Radii.field)
                    .border(2.dp, edge, Radii.field),
                contentAlignment = Alignment.Center,
            ) {
                FixedLetters {
                    val letter = value.getOrNull(index)?.toString().orEmpty()
                    Text(letter, style = LocalPartyType.current.displayM, color = Palette.tx)
                }
            }
        }
    }
}

/** Scanning this with any phone camera opens the room in the browser. */
@Composable
internal fun QrCode(link: String, size: Dp, onClick: (() -> Unit)? = null) {
    val tap = if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick)
    Image(
        painter = rememberQrCodePainter(link) { colors { dark = QrBrush.solid(Palette.ink) } },
        contentDescription = link,
        modifier = tap.background(Palette.tx, Radii.field).padding(Spacing.medium).size(size),
    )
}

@Composable
internal fun Offline(language: Language) {
    OfflineCard(
        LocalizedText("Megszakadt a kapcsolat", "Connection lost")[language],
        LocalizedText(
            "Újracsatlakozás… Amint visszajön a net, ott folytatod, ahol abbahagytad.",
            "Reconnecting… Once the net is back you carry on where you left off.",
        )[language],
    )
}
