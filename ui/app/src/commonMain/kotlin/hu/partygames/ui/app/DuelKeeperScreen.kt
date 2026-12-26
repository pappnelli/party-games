package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import hu.partygames.core.model.Player
import hu.partygames.games.online.table.DuelKeeperAction
import hu.partygames.games.online.table.DuelKeeperView
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.RoleReveal
import hu.partygames.ui.designsystem.RoundIconButton
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.Shout
import hu.partygames.ui.designsystem.Spacing

@Composable
internal fun DuelKeeperScreen(play: Play<DuelKeeperAction, DuelKeeperView>) {
    val view = play.view
    val peeker = view.peeker
    val subtitle = if (peeker == null) play.t("párbaj", "showdown") else play.t("titkos szerep", "secret role")
    GameFrame(
        play = play,
        title = play.t("Párbaj kísérő", "Showdown companion"),
        end = DuelKeeperAction.End,
        heading = deckHeading(subtitle, "duel!", "${view.players.size}"),
        moment = subtitle,
        actions = {
            if (peeker != null && view.secret != null) {
                BigButton(
                    text("Láttam, elrejtem", "Got it, hide")[peeker.language],
                    onClick = { play.send(DuelKeeperAction.Hide) },
                    accent = Accents.green,
                    icon = "eye-slash",
                )
            }
        },
    ) {
        if (peeker == null) Fight(play) else Deal(play, peeker)
    }
}

/** The phone goes round and everybody looks at their own side. */
@Composable
private fun Deal(play: Play<DuelKeeperAction, DuelKeeperView>, peeker: Player) {
    val role = play.view.secret
    if (role == null) {
        HandOver(peeker, Accents.violet) { play.send(DuelKeeperAction.Peek) }
        return
    }
    val language = peeker.language
    RoleReveal("shield", peeker.name, role.label[language], Accents.green)
    Centered(role.goal[language])
}

@Composable
private fun Fight(play: Play<DuelKeeperAction, DuelKeeperView>) {
    val view = play.view
    if (view.winners.isEmpty()) {
        Centered(play.t("Sebnél −, gyógyulásnál +. A kapitány kezd.", "− when hit, + when healed. Captain starts."))
    } else {
        Shout("trophy", view.winners.joinToString { it.label[play.language] }, Accents.yellow, IconGrad.YELLOW)
        Centered(play.t("A „Játék vége” lezárja és kiosztja a pontot.", "“End game” closes it and gives points."))
    }
    view.players.forEachIndexed { seat, player ->
        val life = view.lives[seat]
        val role = view.roles[seat]?.label?.get(play.language)
        SectionCard {
            Caption(listOfNotNull(player.name, role).joinToString(" · "))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val out = life <= 0
                PartyIcon(if (out) "skull" else "heart", grad = if (out) IconGrad.VIOLET else IconGrad.PINK)
                Text(
                    "$life",
                    Modifier.weight(1f),
                    style = LocalPartyType.current.numberL,
                    color = if (out) Palette.tx3 else Palette.tx,
                )
                RoundIconButton("minus", "${player.name} −1", { play.send(DuelKeeperAction.Hurt(player.id)) })
                RoundIconButton("plus", "${player.name} +1", { play.send(DuelKeeperAction.Heal(player.id)) })
            }
        }
    }
}
