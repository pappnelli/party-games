package hu.partygames.ui.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hu.partygames.core.model.Player
import hu.partygames.games.roles.AlibiAction
import hu.partygames.games.roles.AlibiPhase
import hu.partygames.games.roles.AlibiState
import hu.partygames.games.roles.MurderPhase
import hu.partygames.games.roles.MurdererAction
import hu.partygames.games.roles.MurdererState
import hu.partygames.games.roles.SecretRole
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.LocalPartyType
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.PartyIcon
import hu.partygames.ui.designsystem.RoleReveal
import hu.partygames.ui.designsystem.SecretSign
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.Shout
import hu.partygames.ui.designsystem.Spacing
import hu.partygames.ui.designsystem.TextLink
import hu.partygames.ui.designsystem.VoteRow
import hu.partygames.ui.designsystem.WarnRow

private fun SecretRole.title(player: Player): String = when (this) {
    SecretRole.MURDERER -> player.t("Gyilkos", "Murderer")
    SecretRole.DOCTOR -> player.t("Orvos", "Doctor")
    SecretRole.DETECTIVE -> player.t("Nyomozó", "Detective")
    SecretRole.VILLAGER -> player.t("Falusi", "Villager")
}

private val SecretRole.icon: String
    get() = when (this) {
        SecretRole.MURDERER -> "knife"
        SecretRole.DOCTOR -> "first-aid"
        SecretRole.DETECTIVE -> "magnifying-glass"
        SecretRole.VILLAGER -> "smiley"
    }

private val NightPhases = setOf(MurderPhase.KILL, MurderPhase.SAVE, MurderPhase.CHECK, MurderPhase.CHECKED)

@Composable
internal fun MurdererScreen(play: Play<MurdererAction, MurdererState>) {
    val view = play.view
    val dealing = view.phase == MurderPhase.DEAL
    val night = view.phase in NightPhases
    val subtitle = when {
        dealing -> play.t("szereposztás", "roles")
        night -> play.t("${view.night}. éjszaka", "night ${view.night}")
        else -> play.t("${view.night}. nap", "day ${view.night}")
    }
    val tag = when {
        dealing -> "shhh"
        night -> "night"
        else -> "dawn"
    }
    val code = when {
        dealing -> null
        night -> play.t("éjszaka", "night")
        else -> play.t("hajnal", "dawn")
    }
    val moment = if (dealing) "deal" else "night ${view.night}"

    GameFrame(
        play = play,
        title = gameName(play.language, subtitle),
        end = MurdererAction.End,
        heading = deckHeading(subtitle, "").copy(night = night, code = code),
        moment = moment,
        actions = { MurdererButtons(play) },
        aside = {
            if (view.phase == MurderPhase.DAWN) {
                TextLink(play.t("Senkit", "Nobody"), { play.send(MurdererAction.Vote(null)) }, icon = "x-circle")
            }
        },
    ) {
        when (view.phase) {
            MurderPhase.DEAL -> {
                val peeker = view.dealing.peeker(view.players)
                if (view.dealing.showing) {
                    Dealt(play, peeker)
                } else {
                    HandOver(peeker) { play.send(MurdererAction.Peek) }
                }
            }

            MurderPhase.KILL -> {
                Shout("moon-stars", play.t("Mindenki csukja be a szemét!", "Everyone close your eyes!"), Accents.teal)
                Choose(play, "knife", play.t("Gyilkos, nyisd ki, és válassz áldozatot.", "Murderer, pick a victim."))
            }

            MurderPhase.SAVE -> Choose(play, "first-aid", play.t("Orvos, kit mentesz meg?", "Doctor, whom to save?"))

            MurderPhase.CHECK ->
                Choose(play, "magnifying-glass", play.t("Nyomozó, kit vizsgálsz?", "Detective, whom to check?"))

            MurderPhase.CHECKED -> {
                SecretSign(play.t("Csak a nyomozó nézze!", "Detective only!"), open = false)
                RoleReveal(
                    if (view.checkedMurderer) "knife" else "check-circle",
                    play.t("a vizsgálat eredménye", "what you found"),
                    if (view.checkedMurderer) {
                        play.t(
                            "Gyilkos!",
                            "A murderer!",
                        )
                    } else {
                        play.t("Nem gyilkos", "Not a murderer")
                    },
                )
            }

            MurderPhase.DAWN -> Dawn(play)

            MurderPhase.RESULT -> {
                val verdict = if (view.murderersWon) {
                    play.t("A gyilkosok nyertek!", "The murderers win!")
                } else {
                    play.t("A falu nyert!", "The village wins!")
                }
                Shout("trophy", verdict, grad = IconGrad.GOLD)
                view.players.forEach {
                    val role = view.roles[it.id]
                    VoteRow(it.name, role?.title(it), role?.icon ?: "user")
                }
            }
        }
    }
}

@Composable
private fun Dealt(play: Play<MurdererAction, MurdererState>, peeker: Player) {
    val view = play.view
    val role = view.roles[peeker.id] ?: return
    OnlyFor(peeker)
    RoleReveal(role.icon, peeker.t("titkos szereped", "your secret role"), role.title(peeker))
    val partners = view.players.filter { it.id != peeker.id && view.roles[it.id] == SecretRole.MURDERER }
    // The view only holds another role for a murderer, who may know their partners.
    if (partners.isNotEmpty()) {
        WarnRow("${peeker.t("Társaid", "Your partners")}: ${partners.joinToString { it.name }}", "users")
    }
}

/** What one role does in the night, with the names to tap. */
@Composable
private fun Choose(play: Play<MurdererAction, MurdererState>, icon: String, task: String) {
    SectionCard(accent = Accents.violet.glow) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PartyIcon(icon, grad = IconGrad.VIOLET, size = 28.dp)
            Text(task, Modifier.weight(1f), style = LocalPartyType.current.titleM, color = Palette.tx)
        }
    }
    PlayerChips(play.view.alive, emptySet()) { play.send(MurdererAction.Choose(it)) }
}

@Composable
private fun Dawn(play: Play<MurdererAction, MurdererState>) {
    val view = play.view
    Shout("sun-horizon", play.t("Ébredjetek!", "Wake up!"), Accents.orange, IconGrad.ORANGE)
    val victim = view.victim
    if (victim == null) {
        Centered(play.t("Mindenki túlélte az éjszakát.", "Everyone survived the night."))
    } else {
        RoleReveal("skull", play.t("az éjjel eltűnt", "gone in the night"), victim.name)
    }
    Centered(play.t("Beszéljétek meg, kit küldtök ki:", "Discuss, then vote someone out:"))
    PlayerChips(view.alive, emptySet()) { play.send(MurdererAction.Vote(it)) }
}

@Composable
private fun MurdererButtons(play: Play<MurdererAction, MurdererState>) {
    val view = play.view
    when {
        view.phase == MurderPhase.DEAL && view.dealing.showing ->
            HideButton(view.dealing.peeker(view.players)) { play.send(MurdererAction.Hide) }

        view.phase == MurderPhase.CHECKED -> BigButton(
            play.t("Láttam, csukom a szemem", "Seen it, eyes shut"),
            onClick = { play.send(MurdererAction.Sleep) },
            icon = "moon-stars",
        )
    }
}

@Composable
internal fun AlibiScreen(play: Play<AlibiAction, AlibiState>) {
    val view = play.view
    val case = view.case ?: return
    val names = view.suspects.joinToString(" + ") { it.name }
    val subtitle = when (view.phase) {
        AlibiPhase.CASE -> play.t("az ügy", "the case")
        AlibiPhase.PREPARE -> play.t("egyeztetés", "preparation")
        AlibiPhase.QUESTION -> play.t("kihallgatás", "questioning")
        AlibiPhase.JUDGE, AlibiPhase.RESULT -> play.t("ítélet", "verdict")
    }

    val busted = view.phase == AlibiPhase.RESULT && view.caught
    val tag = if (busted) "busted" else "alibi"

    GameFrame(
        play = play,
        title = gameName(play.language, names),
        end = AlibiAction.End,
        heading = deckHeading(subtitle, names),
        moment = names,
        actions = { AlibiButtons(play) },
    ) {
        when (view.phase) {
            AlibiPhase.CASE -> {
                DeckCard(view.players, play.language, play.t("Az ügy", "The case")) {
                    case.text[it]
                }
                WarnRow(play.t("A gyanúsítottak: $names", "The suspects: $names"), "users")
            }

            AlibiPhase.PREPARE -> {
                Centered(
                    play.t(
                        "$names, vonuljatok félre, és egyeztessétek, mit csináltatok!",
                        "$names, step aside and agree on your story!",
                    ),
                )
                Countdown(view.prepareSeconds, view.phase, ring = true) {}
            }

            AlibiPhase.QUESTION -> Questioning(play)

            AlibiPhase.JUDGE -> {
                Centered(play.t("Koppintsatok, ahol eltért a két válasz:", "Tap where the answers differed:"))
                view.questions.forEachIndexed { index, question ->
                    val text = shared(view.players, play.language) { question.text[it] }
                    Answer(text, index in view.mismatches) { play.send(AlibiAction.Mismatch(index)) }
                }
            }

            AlibiPhase.RESULT -> {
                val caught = view.caught
                val verdict = if (caught) play.t("Lebuktak!", "Busted!") else play.t("Megúszták!", "They got away!")
                Shout(if (caught) "siren" else "smiley", verdict)
                Centered("${play.t("Eltérések", "Mismatches")}: ${view.mismatches.size} / ${view.questions.size}")
            }
        }
    }
}

@Composable
private fun Questioning(play: Play<AlibiAction, AlibiState>) {
    val view = play.view
    val suspect = view.suspects[view.suspect]
    val other = view.suspects[1 - view.suspect]
    BigName(play.t("gyanúsított", "suspect"), suspect.name, suspect.light)
    WarnRow(play.t("${other.name} várjon kint!", "${other.name} waits outside!"))
    val number = "${play.t("Kérdés", "Question")} ${view.question + 1}/${view.questions.size}"
    DeckCard(view.players, suspect.language, number) {
        view.questions[view.question].text[it]
    }
}

/** One question of the verdict, marked where the two stories differ. */
@Composable
private fun Answer(question: String, differs: Boolean, onClick: () -> Unit) {
    SectionCard(accent = if (differs) Palette.pink else null, onClick = onClick) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(question, Modifier.weight(1f), style = LocalPartyType.current.bodyL, color = Palette.tx)
            val grad = if (differs) IconGrad.PINK else IconGrad.GREEN
            PartyIcon(if (differs) "x-circle" else "check-circle", grad = grad, size = 24.dp)
        }
    }
}

@Composable
private fun AlibiButtons(play: Play<AlibiAction, AlibiState>) {
    val view = play.view
    val (text, action) = when (view.phase) {
        AlibiPhase.CASE -> play.t("Egyeztethettek", "Start preparing") to AlibiAction.Continue

        AlibiPhase.PREPARE -> play.t("Kezdődjön a kihallgatás", "Start the questioning") to AlibiAction.Continue

        AlibiPhase.QUESTION -> {
            val answered = play.t("Válaszolt", "Answered")
            "$answered (${view.question + 1}/${view.questions.size})" to AlibiAction.Answered
        }

        AlibiPhase.JUDGE -> play.t("Ítélet", "Verdict") to AlibiAction.Verdict

        AlibiPhase.RESULT -> play.t("Vége", "Finish") to AlibiAction.Continue
    }
    BigButton(text, onClick = { play.send(action) })
}
