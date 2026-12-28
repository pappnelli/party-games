package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Player
import hu.partygames.games.roles.InsiderAction
import hu.partygames.games.roles.InsiderPhase
import hu.partygames.games.roles.InsiderState
import hu.partygames.games.roles.SpyAction
import hu.partygames.games.roles.SpyPhase
import hu.partygames.games.roles.SpyState
import hu.partygames.games.roles.topicName
import hu.partygames.games.roles.topicWords
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.RoleReveal
import hu.partygames.ui.designsystem.SecondaryButton as PartySecondaryButton
import hu.partygames.ui.designsystem.SectionCard
import hu.partygames.ui.designsystem.Shout
import hu.partygames.ui.designsystem.Sticker
import hu.partygames.ui.designsystem.WordGrid

/** Text in one player's own language. */
internal fun Player.t(hu: String, en: String): String = LocalizedText(hu, en)[language]

/** The button that hides a secret again, in its reader's language. */
@Composable
internal fun HideButton(reader: Player, onClick: () -> Unit) {
    BigButton(
        reader.t("Láttam, elrejtem", "Got it, hide"),
        onClick = onClick,
        accent = Accents.violet,
        icon = "eye-slash",
    )
}

@Composable
internal fun InsiderScreen(play: Play<InsiderAction, InsiderState>) {
    val view = play.view
    view.word ?: return
    val round = "${view.round}/${view.totalRounds}"
    val subtitle = when (view.phase) {
        InsiderPhase.DEAL -> play.t("szereposztás", "roles")
        InsiderPhase.QUESTIONS -> play.t("kérdések", "questions")
        InsiderPhase.VOTE -> play.t("szavazás", "vote")
        InsiderPhase.RESULT -> play.t("eredmény", "result")
    }

    GameFrame(
        play = play,
        title = gameName(play.language, round),
        end = InsiderAction.End,
        heading = deckHeading(subtitle, "mole", round),
        moment = round,
        actions = { InsiderButtons(play) },
    ) {
        when (view.phase) {
            InsiderPhase.DEAL -> {
                val peeker = view.dealing.peeker(view.players)
                if (view.dealing.showing) {
                    InsiderRole(play, peeker)
                } else {
                    HandOver(peeker, Accents.violet) { play.send(InsiderAction.Peek) }
                }
            }

            InsiderPhase.QUESTIONS -> {
                Shout("graduation-cap", play.t("A mester: ${view.master.name}", "Master: ${view.master.name}"))
                Centered(
                    play.t(
                        "Kérdezzetek igen/nem kérdéseket, a mester válaszol. Találjátok ki a szót!",
                        "Ask yes/no questions, the master answers. Find the word!",
                    ),
                )
                Countdown(view.seconds, view.round, ring = Accents.violet) { play.send(InsiderAction.TimeUp) }
            }

            InsiderPhase.VOTE -> {
                Shout("detective", play.t("Ki volt a beépített?", "Who was the insider?"))
                TogetherCount(play.language)
                PlayerChips(view.players - view.master, emptySet()) { play.send(InsiderAction.Accuse(it)) }
            }

            InsiderPhase.RESULT -> InsiderResult(play)
        }
    }
}

@Composable
private fun InsiderRole(play: Play<InsiderAction, InsiderState>, peeker: Player) {
    val view = play.view
    val word = view.word ?: return
    val insider = peeker.id == view.insider
    val (icon, title) = when {
        peeker.id == view.master.id -> "graduation-cap" to peeker.t("Te vagy a mester", "You are the master")
        insider -> "detective" to peeker.t("Te vagy a beépített ember!", "You are the insider!")
        else -> "smiley" to peeker.t("Egyszerű játékos vagy", "You are a regular player")
    }
    RoleReveal(icon, peeker.t("titkos szereped", "your secret role"), title)
    if (insider) {
        Centered(
            peeker.t("Tereld észrevétlenül a többieket a szó felé.", "Steer the others to it without being noticed."),
        )
    }
    if (view.wordVisible) {
        DeckCard(listOf(peeker), peeker.language, peeker.t("A szó", "The word"), accent = Accents.violet) {
            word.text[it]
        }
    }
}

@Composable
private fun InsiderResult(play: Play<InsiderAction, InsiderState>) {
    val view = play.view
    val word = view.word ?: return
    DeckCard(view.players, play.language, play.t("A szó", "The word"), accent = Accents.violet) { word.text[it] }
    val insider = view.players.firstOrNull { it.id == view.insider }
    RoleReveal("detective", play.t("a beépített ember", "the insider"), insider?.name.orEmpty())
    val verdict = when {
        !view.wordFound -> play.t("Nem lett meg a szó: mindenki veszít.", "No word: everyone loses.")
        view.accused?.id == view.insider -> play.t("Lebukott!", "Caught!")
        else -> play.t("Megúszta!", "Got away with it!")
    }
    Centered(verdict)
}

@Composable
private fun InsiderButtons(play: Play<InsiderAction, InsiderState>) {
    val view = play.view
    when (view.phase) {
        InsiderPhase.DEAL -> if (view.dealing.showing) {
            HideButton(view.dealing.peeker(view.players)) { play.send(InsiderAction.Hide) }
        }

        InsiderPhase.QUESTIONS -> BigButton(
            play.t("Kitaláltuk!", "We got it!"),
            onClick = { play.send(InsiderAction.Found) },
            accent = Accents.green,
            icon = "check-circle",
        )

        InsiderPhase.RESULT -> BigButton(
            play.t("Következő", "Next"),
            onClick = { play.send(InsiderAction.Next) },
            accent = Accents.violet,
        )

        InsiderPhase.VOTE -> Unit
    }
}

@Composable
internal fun SpyScreen(play: Play<SpyAction, SpyState>) {
    val view = play.view
    view.place ?: return
    val round = "${view.round}/${view.totalRounds}"
    val subtitle = when (view.phase) {
        SpyPhase.DEAL -> play.t("szereposztás", "roles")
        SpyPhase.TALK -> play.t("beszélgetés", "talk")
        SpyPhase.VOTE -> play.t("szavazás", "vote")
        SpyPhase.GUESS -> play.t("a kém tippel", "the spy guesses")
        SpyPhase.RESULT -> play.t("eredmény", "result")
    }

    GameFrame(
        play = play,
        title = gameName(play.language, round),
        end = SpyAction.End,
        heading = deckHeading(subtitle, "spy", round),
        moment = round,
        actions = { SpyButtons(play) },
    ) {
        when (view.phase) {
            SpyPhase.DEAL -> {
                val peeker = view.dealing.peeker(view.players)
                if (view.dealing.showing) {
                    SpyRole(play, peeker)
                } else {
                    HandOver(peeker, Accents.violet) { play.send(SpyAction.Peek) }
                }
            }

            SpyPhase.TALK -> {
                Countdown(view.seconds, view.round, Accents.violet, play.t("kérdezzetek", "ask away")) {
                    play.send(SpyAction.GoVote)
                }
                Centered(
                    play.t(
                        "Kérdezzétek egymást! Kezd: ${view.starter.name}.",
                        "Question each other! ${view.starter.name} starts.",
                    ),
                )
                Places(play)
            }

            SpyPhase.VOTE -> {
                Shout("detective", play.t("Ki a kém?", "Who is the spy?"))
                TogetherCount(play.language)
                PlayerChips(view.players, emptySet()) { play.send(SpyAction.Accuse(it)) }
            }

            SpyPhase.GUESS -> {
                Shout("map-pin", play.t("A kém mondja ki a helyszínt!", "Spy, name the place!"))
                Places(play)
            }

            SpyPhase.RESULT -> SpyResult(play)
        }
    }
}

@Composable
private fun SpyRole(play: Play<SpyAction, SpyState>, peeker: Player) {
    val view = play.view
    val place = view.place ?: return
    if (view.spy == peeker.id) {
        val kicker = peeker.t("titkos szereped", "your secret role")
        RoleReveal("detective", kicker, peeker.t("Te vagy a kém!", "You are the spy!"))
        Centered(peeker.t("Találd ki, hol vagytok, mielőtt lebuksz.", "Work out where you are before they get you."))
    } else {
        val roles = place.text[peeker.language].topicWords()
        RoleReveal("map-pin", peeker.t("a helyszín", "the place"), place.text[peeker.language].topicName())
        val role = roles[view.dealing.index % roles.size]
        RoleLine("user", "${peeker.t("A szereped", "Your role")}: $role", IconGrad.TEAL)
        BadCardButton(place.text, peeker.language)
    }
    Sticker("top secret")
}

@Composable
private fun SpyResult(play: Play<SpyAction, SpyState>) {
    val view = play.view
    val place = view.place ?: return
    val spy = view.players.firstOrNull { it.id == view.spy }
    RoleReveal("detective", play.t("a kém", "the spy"), spy?.name.orEmpty())
    DeckCard(
        view.players,
        play.language,
        play.t("A helyszín", "The place"),
        accent = Accents.violet,
        card = place.text,
    ) {
        place.text[it].topicName()
    }
    Centered(if (view.spyWon) play.t("A kém nyert!", "The spy wins!") else play.t("A társaság nyert!", "You win!"))
}

@Composable
private fun Places(play: Play<SpyAction, SpyState>) {
    val view = play.view
    val places = view.places.map { place -> shared(view.players, play.language) { place.text[it].topicName() } }
    SectionCard {
        Caption(play.t("Lehetséges helyszínek", "Possible places"))
        WordGrid(places)
    }
}

@Composable
private fun SpyButtons(play: Play<SpyAction, SpyState>) {
    val view = play.view
    when (view.phase) {
        SpyPhase.DEAL -> if (view.dealing.showing) {
            HideButton(view.dealing.peeker(view.players)) { play.send(SpyAction.Hide) }
        }

        SpyPhase.TALK -> {
            BigButton(play.t("Szavazzunk", "Let's vote"), { play.send(SpyAction.GoVote) }, accent = Accents.violet)
            PartySecondaryButton(
                play.t("A kém felfedi magát és tippel", "The spy reveals and guesses"),
                { play.send(SpyAction.SpyGuesses) },
                accent = Accents.violet,
            )
        }

        SpyPhase.GUESS -> {
            BigButton(
                play.t("Eltalálta", "Guessed it"),
                onClick = { play.send(SpyAction.Guess(true)) },
                accent = Accents.green,
                icon = "check-circle",
            )
            PartySecondaryButton(
                play.t("Nem találta el", "Missed"),
                { play.send(SpyAction.Guess(false)) },
                accent = Accents.violet,
                icon = "x-circle",
            )
        }

        SpyPhase.RESULT ->
            BigButton(play.t("Következő", "Next"), { play.send(SpyAction.Next) }, accent = Accents.violet)

        SpyPhase.VOTE -> Unit
    }
}
