package hu.partygames.ui.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Player
import hu.partygames.games.roles.AlibiAction
import hu.partygames.games.roles.AlibiPhase
import hu.partygames.games.roles.AlibiState
import hu.partygames.games.roles.InsiderAction
import hu.partygames.games.roles.InsiderPhase
import hu.partygames.games.roles.InsiderState
import hu.partygames.games.roles.MurderPhase
import hu.partygames.games.roles.MurdererAction
import hu.partygames.games.roles.MurdererState
import hu.partygames.games.roles.SecretRole
import hu.partygames.games.roles.SpyAction
import hu.partygames.games.roles.SpyPhase
import hu.partygames.games.roles.SpyState
import hu.partygames.games.roles.topicName
import hu.partygames.games.roles.topicWords
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.SectionCard

/** Text in one player's own language. */
internal fun Player.t(hu: String, en: String): String = LocalizedText(hu, en)[language]

@Composable
internal fun InsiderScreen(play: Play<InsiderAction, InsiderState>) {
    val view = play.view
    val word = view.word ?: return

    GameFrame(play = play, title = "${view.round}/${view.totalRounds}", end = InsiderAction.End) {
        when (view.phase) {
            InsiderPhase.DEAL -> {
                val peeker = view.dealing.peeker(view.players)
                if (!view.dealing.showing) {
                    HandOver(peeker) { play.send(InsiderAction.Peek) }
                } else {
                    Headline(
                        when (peeker.id) {
                            view.master.id -> peeker.t("🎓 Te vagy a mester", "🎓 You are the master")
                            view.insider -> peeker.t("🕵️ Te vagy a beépített ember", "🕵️ You are the insider")
                            else -> peeker.t("🙂 Egyszerű játékos vagy", "🙂 You are a regular player")
                        },
                    )
                    if (view.wordVisible) {
                        BilingualCard(listOf(peeker), peeker.language, word.text) { word.text[it] }
                    }
                    if (peeker.id == view.insider) {
                        Note(
                            peeker.t(
                                "Tereld észrevétlenül a többieket a szó felé.",
                                "Steer the others to it without being noticed.",
                            ),
                        )
                    }
                    BigButton(peeker.t("Láttam, elrejtem", "Got it, hide"), onClick = {
                        play.send(InsiderAction.Hide)
                    })
                }
            }

            InsiderPhase.QUESTIONS -> {
                Headline("🎓 ${view.master.name}")
                Note(
                    play.t(
                        "Kérdezzetek igen/nem kérdéseket, a mester válaszol. Találjátok ki a szót!",
                        "Ask yes/no questions, the master answers. Find the word!",
                    ),
                )
                Countdown(view.seconds, view.round) { play.send(InsiderAction.TimeUp) }
                BigButton(play.t("Kitaláltuk!", "We got it!"), onClick = { play.send(InsiderAction.Found) })
            }

            InsiderPhase.VOTE -> {
                Headline(play.t("Ki volt a beépített?", "Who was the insider?"))
                PlayerChips(view.players - view.master, emptySet()) { play.send(InsiderAction.Accuse(it)) }
            }

            InsiderPhase.RESULT -> {
                BilingualCard(view.players, play.language, word.text) { word.text[it] }
                val insider = view.players.firstOrNull { it.id == view.insider }
                Headline("🕵️ ${insider?.name}")
                Note(
                    when {
                        !view.wordFound -> play.t("Nem lett meg a szó: mindenki veszít.", "No word: everyone loses.")
                        view.accused?.id == view.insider -> play.t("Lebukott!", "Caught!")
                        else -> play.t("Megúszta!", "Got away with it!")
                    },
                )
                BigButton(play.t("Következő", "Next"), onClick = { play.send(InsiderAction.Next) })
            }
        }
    }
}

@Composable
internal fun SpyScreen(play: Play<SpyAction, SpyState>) {
    val view = play.view
    val place = view.place ?: return

    @Composable
    fun Places() {
        SectionCard {
            Text(play.t("Lehetséges helyszínek", "Possible places"), style = MaterialTheme.typography.titleMedium)
            val places = view.places.map { place -> shared(view.players, play.language) { place.text[it].topicName() } }
            Text(places.joinToString(" · "))
        }
    }

    GameFrame(play = play, title = "${view.round}/${view.totalRounds}", end = SpyAction.End) {
        when (view.phase) {
            SpyPhase.DEAL -> {
                val peeker = view.dealing.peeker(view.players)
                if (!view.dealing.showing) {
                    HandOver(peeker) { play.send(SpyAction.Peek) }
                } else {
                    if (view.spy == peeker.id) {
                        Headline(peeker.t("🕵️ Te vagy a kém!", "🕵️ You are the spy!"))
                        Note(peeker.t("Találd ki, hol vagytok.", "Work out where you all are."))
                    } else {
                        val roles = place.text[peeker.language].topicWords()
                        Headline("📍 ${place.text[peeker.language].topicName()}")
                        Note("${peeker.t("A szereped", "Your role")}: ${roles[view.dealing.index % roles.size]}")
                        BadCardButton(place.text, peeker.language)
                    }
                    BigButton(peeker.t("Láttam, elrejtem", "Got it, hide"), onClick = { play.send(SpyAction.Hide) })
                }
            }

            SpyPhase.TALK -> {
                Note(
                    play.t(
                        "Kérdezzétek egymást! Kezd: ${view.starter.name}.",
                        "Question each other! ${view.starter.name} starts.",
                    ),
                )
                Countdown(view.seconds, view.round) { play.send(SpyAction.GoVote) }
                BigButton(play.t("Szavazzunk", "Let's vote"), onClick = { play.send(SpyAction.GoVote) })
                SecondaryButton(play.t("A kém felfedi magát és tippel", "The spy reveals and guesses")) {
                    play.send(SpyAction.SpyGuesses)
                }
                Places()
            }

            SpyPhase.VOTE -> {
                Headline(play.t("Ki a kém?", "Who is the spy?"))
                PlayerChips(view.players, emptySet()) { play.send(SpyAction.Accuse(it)) }
            }

            SpyPhase.GUESS -> {
                Note(play.t("A kém mondja ki a helyszínt!", "Spy, name the place!"))
                BigButton(play.t("Eltalálta", "Guessed it"), onClick = { play.send(SpyAction.Guess(true)) })
                SecondaryButton(play.t("Nem találta el", "Missed")) { play.send(SpyAction.Guess(false)) }
                Places()
            }

            SpyPhase.RESULT -> {
                Headline("🕵️ ${view.players.firstOrNull { it.id == view.spy }?.name}")
                BilingualCard(view.players, play.language, place.text) { place.text[it].topicName() }
                Note(
                    if (view.spyWon) {
                        play.t("A kém nyert!", "The spy wins!")
                    } else {
                        play.t("A társaság nyert!", "The group wins!")
                    },
                )
                BigButton(play.t("Következő", "Next"), onClick = { play.send(SpyAction.Next) })
            }
        }
    }
}

private fun SecretRole.title(player: Player): String = when (this) {
    SecretRole.MURDERER -> player.t("🔪 Gyilkos", "🔪 Murderer")
    SecretRole.DOCTOR -> player.t("🩺 Orvos", "🩺 Doctor")
    SecretRole.DETECTIVE -> player.t("🔍 Nyomozó", "🔍 Detective")
    SecretRole.VILLAGER -> player.t("🙂 Falusi", "🙂 Villager")
}

@Composable
internal fun MurdererScreen(play: Play<MurdererAction, MurdererState>) {
    val view = play.view

    @Composable
    fun Choose() {
        PlayerChips(view.alive, emptySet()) { play.send(MurdererAction.Choose(it)) }
    }

    GameFrame(
        play = play,
        title = if (view.phase == MurderPhase.DEAL) "🔪" else "🌙 ${view.night}",
        end = MurdererAction.End,
    ) {
        when (view.phase) {
            MurderPhase.DEAL -> {
                val peeker = view.dealing.peeker(view.players)
                if (!view.dealing.showing) {
                    HandOver(peeker) { play.send(MurdererAction.Peek) }
                } else {
                    Headline(view.roles[peeker.id]?.title(peeker).orEmpty())
                    val partners = view.players.filter {
                        it.id != peeker.id && view.roles[it.id] == SecretRole.MURDERER
                    }
                    if (partners.isNotEmpty()) {
                        Note("${peeker.t("Társaid", "Your partners")}: ${partners.joinToString { it.name }}")
                    }
                    BigButton(peeker.t("Láttam, elrejtem", "Got it, hide"), onClick = {
                        play.send(MurdererAction.Hide)
                    })
                }
            }

            MurderPhase.KILL -> {
                Headline(play.t("Mindenki csukja be a szemét!", "Everyone close your eyes!"))
                Note(play.t("Gyilkos, nyisd ki, és válassz áldozatot.", "Murderer, open yours and pick a victim."))
                Choose()
            }

            MurderPhase.SAVE -> {
                Headline(play.t("Orvos, kit mentesz meg?", "Doctor, whom do you save?"))
                Choose()
            }

            MurderPhase.CHECK -> {
                Headline(play.t("Nyomozó, kit vizsgálsz?", "Detective, whom do you check?"))
                Choose()
            }

            MurderPhase.CHECKED -> {
                Headline(if (view.checkedMurderer) "👍 🔪" else "👎")
                BigButton(play.t("Láttam, csukom a szemem", "Seen it, eyes shut"), onClick = {
                    play.send(MurdererAction.Sleep)
                })
            }

            MurderPhase.DAWN -> {
                Headline(play.t("☀️ Ébredjetek!", "☀️ Wake up!"))
                Headline(
                    view.victim?.let { "💀 ${it.name}" }
                        ?: play.t("Mindenki túlélte az éjszakát.", "Everyone survived the night."),
                )
                Note(play.t("Beszéljétek meg, kit küldtök ki:", "Discuss, then vote someone out:"))
                PlayerChips(view.alive, emptySet()) { play.send(MurdererAction.Vote(it)) }
                SecondaryButton(play.t("Senkit", "Nobody")) { play.send(MurdererAction.Vote(null)) }
            }

            MurderPhase.RESULT -> {
                Headline(
                    if (view.murderersWon) {
                        play.t("A gyilkosok nyertek!", "The murderers win!")
                    } else {
                        play.t("A falu nyert!", "The village wins!")
                    },
                )
                SectionCard {
                    view.players.forEach { Text("${it.name}: ${view.roles[it.id]?.title(it).orEmpty()}") }
                }
            }
        }
    }
}

@Composable
internal fun AlibiScreen(play: Play<AlibiAction, AlibiState>) {
    val view = play.view
    val case = view.case ?: return
    val names = view.suspects.joinToString(" + ") { it.name }

    GameFrame(play = play, title = "⚖️ $names", end = AlibiAction.End) {
        when (view.phase) {
            AlibiPhase.CASE -> {
                BilingualCard(view.players, play.language, case.text) { case.text[it] }
                Note(play.t("A gyanúsítottak: $names", "The suspects: $names"))
                BigButton(play.t("Egyeztethettek", "Start preparing"), onClick = { play.send(AlibiAction.Continue) })
            }

            AlibiPhase.PREPARE -> {
                Note(
                    play.t(
                        "$names, vonuljatok félre, és egyeztessétek, mit csináltatok!",
                        "$names, step aside and agree on your story!",
                    ),
                )
                Countdown(view.prepareSeconds, view.phase) {}
                BigButton(play.t("Kezdődjön a kihallgatás", "Start the questioning"), onClick = {
                    play.send(AlibiAction.Continue)
                })
            }

            AlibiPhase.QUESTION -> {
                val suspect = view.suspects[view.suspect]
                val other = view.suspects[1 - view.suspect]
                Headline(suspect.name)
                Note(play.t("${other.name} várjon kint!", "${other.name} waits outside!"))
                val asked = view.questions[view.question].text
                BilingualCard(view.players, suspect.language, asked) { asked[it] }
                BigButton(
                    "${play.t("Válaszolt", "Answered")} (${view.question + 1}/${view.questions.size})",
                    onClick = { play.send(AlibiAction.Answered) },
                )
            }

            AlibiPhase.JUDGE -> {
                Note(play.t("Koppintsatok, ahol eltért a két válasz:", "Tap where the answers differed:"))
                view.questions.forEachIndexed { index, question ->
                    val mark = if (index in view.mismatches) "❌" else "✔"
                    SecondaryButton("$mark ${shared(view.players, play.language) { question.text[it] }}") {
                        play.send(AlibiAction.Mismatch(index))
                    }
                }
                BigButton(play.t("Ítélet", "Verdict"), onClick = { play.send(AlibiAction.Verdict) })
            }

            AlibiPhase.RESULT -> {
                Headline(
                    if (view.caught) {
                        play.t("🚔 Lebuktak!", "🚔 Busted!")
                    } else {
                        play.t("😇 Megúszták!", "😇 They got away!")
                    },
                )
                Note("${play.t("Eltérések", "Mismatches")}: ${view.mismatches.size}")
                BigButton(play.t("Vége", "Finish"), onClick = { play.send(AlibiAction.Continue) })
            }
        }
    }
}
