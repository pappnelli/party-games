package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import hu.partygames.games.drawing.FakeArtistAction
import hu.partygames.games.drawing.FakeArtistState
import hu.partygames.games.drawing.FakePhase
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.Caption
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.InkLegend
import hu.partygames.ui.designsystem.RoleReveal
import hu.partygames.ui.designsystem.SecretWord
import hu.partygames.ui.designsystem.Shout
import hu.partygames.ui.designsystem.VoteRow

@Composable
internal fun FakeArtistScreen(play: Play<FakeArtistAction, FakeArtistState>) {
    val view = play.view
    val card = view.card ?: return
    val round = "${view.round}/${view.totalRounds}"
    val (subtitle, tag) = when (view.phase) {
        FakePhase.PASS, FakePhase.SECRET -> play.t("titkos szerep", "secret role") to "psst!"
        FakePhase.DRAW -> play.t("közös rajz", "one drawing") to "draw!"
        FakePhase.VOTE -> play.t("szavazás", "vote") to "vote!"
        FakePhase.GUESS -> play.t("utolsó esély", "last chance") to "guess"
        FakePhase.RESULT -> play.t("eredmény", "result") to "result"
    }
    val category = shared(view.players, play.language) { card.text[it].substringBefore(':') }

    GameFrame(
        play = play,
        title = gameName(play.language, round),
        end = FakeArtistAction.End,
        heading = deckHeading(subtitle, tag, round),
        moment = round,
        actions = { FakeButtons(play) },
    ) {
        when (view.phase) {
            FakePhase.PASS -> HandOver(view.peeker, Accents.yellow) { play.send(FakeArtistAction.Peek) }

            FakePhase.SECRET -> FakeSecret(play)

            FakePhase.DRAW -> {
                BigName(play.t("rajzol", "drawing"), view.artist.name, Accents.yellow)
                Centered("$category · ${play.t("húzz egyetlen vonalat!", "draw a single line!")}")
                DrawingBoard(view.strokes, ink = view.strokes.size % view.players.size, night = true) { stroke, _ ->
                    play.send(FakeArtistAction.Draw(stroke))
                }
                InkLegend(view.players.map { it.name })
            }

            FakePhase.VOTE -> {
                Caption(play.t("téma: $category", "topic: $category"))
                DrawingBoard(view.strokes, night = true)
                InkLegend(view.players.map { it.name })
                Centered(play.t("Ki a hamis művész?", "Who is the fake?"))
                TogetherCount(play.language)
                view.players.forEach { player ->
                    VoteRow(player.name, onClick = { play.send(FakeArtistAction.Accuse(player.id)) })
                }
            }

            FakePhase.GUESS -> {
                val caught = view.accused?.name.orEmpty()
                Shout("detective", play.t("Lebukott: $caught!", "Caught: $caught!"), Accents.yellow, IconGrad.YELLOW)
                Centered(play.t("Utolsó esély: mit rajzoltunk?", "Last chance: what did we draw?"))
                DrawingBoard(view.strokes, night = true)
            }

            FakePhase.RESULT -> {
                val fake = view.players.firstOrNull { it.id == view.fake }?.name.orEmpty()
                BigName(play.t("a hamis művész", "the fake artist"), fake, Accents.yellow)
                Centered(
                    if (view.fakeWon) {
                        play.t("A hamis művész nyert!", "The fake wins!")
                    } else {
                        play.t("A művészek nyertek!", "The artists win!")
                    },
                )
                SecretWord(play.t("ezt rajzoltuk", "we drew"), shared(view.players, play.language) { card.text[it] })
                BadCardButton(card.text, play.language)
                DrawingBoard(view.strokes, night = true)
            }
        }
    }
}

/** What the one peeking is told: the word, or that they are the fake. */
@Composable
private fun FakeSecret(play: Play<FakeArtistAction, FakeArtistState>) {
    val view = play.view
    val card = view.card ?: return
    val peeker = view.peeker
    val text = card.text[peeker.language]
    val category = text.substringBefore(':')
    if (view.wordVisible) {
        RoleReveal("paint-brush", peeker.t("művész vagy", "you are an artist"), category, Accents.yellow)
        SecretWord(peeker.t("ezt rajzoljuk", "we are drawing"), text.substringAfter(':').trim())
        BadCardButton(card.text, peeker.language)
    } else {
        RoleReveal(
            "detective",
            peeker.t("titkos szerep", "secret role"),
            peeker.t("Te vagy a hamis művész", "You are the fake artist"),
            Accents.yellow,
        )
        SecretWord(peeker.t("a téma", "the topic"), category, "question")
        Centered(peeker.t("Húzz egy vonalat, mintha tudnád, és ne bukj le.", "Draw as if you knew. Don't get caught."))
    }
}

@Composable
private fun FakeButtons(play: Play<FakeArtistAction, FakeArtistState>) {
    val view = play.view
    when (view.phase) {
        FakePhase.PASS, FakePhase.DRAW, FakePhase.VOTE -> Unit

        FakePhase.SECRET -> BigButton(
            view.peeker.t("Láttam, elrejtem", "Got it, hide"),
            onClick = { play.send(FakeArtistAction.Hide) },
            accent = Accents.yellow,
            icon = "eye-slash",
        )

        FakePhase.GUESS -> {
            BigButton(
                play.t("Eltalálta", "Guessed it"),
                onClick = { play.send(FakeArtistAction.Guess(true)) },
                accent = Accents.yellow,
                icon = "check-circle",
            )
            SecondaryButton(play.t("Nem találta el", "Missed")) { play.send(FakeArtistAction.Guess(false)) }
        }

        FakePhase.RESULT -> BigButton(
            play.t("Következő", "Next"),
            onClick = { play.send(FakeArtistAction.Next) },
            accent = Accents.yellow,
        )
    }
}
