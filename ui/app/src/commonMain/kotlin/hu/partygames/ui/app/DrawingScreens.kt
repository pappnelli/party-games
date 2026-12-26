package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import hu.partygames.games.drawing.FakeArtistAction
import hu.partygames.games.drawing.FakeArtistState
import hu.partygames.games.drawing.FakePhase
import hu.partygames.games.drawing.SketchAction
import hu.partygames.games.drawing.SketchPhase
import hu.partygames.games.drawing.SketchState
import hu.partygames.games.drawing.Stroke
import hu.partygames.games.drawing.Technique
import hu.partygames.ui.designsystem.BigButton

private fun Technique.title(play: Play<*, *>): String = when (this) {
    Technique.DRAW -> play.t("🎨 Rajzold le!", "🎨 Draw it!")
    Technique.MIME -> play.t("🙆 Mutogasd el!", "🙆 Mime it!")
    Technique.DESCRIBE -> play.t("🗣 Írd körül!", "🗣 Describe it!")
    Technique.AIR -> play.t("✨ Rajzold a levegőbe!", "✨ Draw it in the air!")
}

@Composable
internal fun SketchScreen(play: Play<SketchAction, SketchState>) {
    val view = play.view
    val card = view.card ?: return
    val performer = view.performer
    val teams = view.teams
    val team = if (teams) " · ${play.t("csapat", "team")} ${view.team(performer) + 1}" else ""

    GameFrame(play = play, title = "${view.turn + 1}/${view.totalTurns}$team", end = SketchAction.End) {
        when (view.phase) {
            SketchPhase.PASS -> HandOver(performer) { play.send(SketchAction.Show) }

            SketchPhase.SECRET -> {
                Headline(view.technique.title(play))
                BilingualCard(listOf(performer), performer.language, card.text) { card.text[it] }
                view.linesLeft?.let {
                    if (view.technique == Technique.DRAW) Note(performer.t("Vonalak: $it", "Lines: $it"))
                }
                BigButton(performer.t("Indulhat az idő", "Start the clock"), onClick = {
                    play.send(SketchAction.Start)
                })
            }

            SketchPhase.PERFORM, SketchPhase.JUDGE -> {
                if (view.phase == SketchPhase.PERFORM) {
                    Countdown(view.seconds, view.turn) { play.send(SketchAction.TimeUp) }
                } else {
                    Headline(play.t("Lejárt az idő!", "Time is up!"))
                    BilingualCard(view.players, play.language, card.text) { card.text[it] }
                }
                if (view.technique == Technique.AIR) {
                    val draw: ((Stroke, Boolean) -> Unit)? = if (view.phase == SketchPhase.PERFORM) {
                        { stroke, _ -> play.send(SketchAction.Draw(stroke)) }
                    } else {
                        null
                    }
                    AirSheet(view.strokes, performer.language, onStroke = draw)
                }
                if (view.technique == Technique.DRAW) {
                    view.linesLeft?.let { Note("✏️ $it") }
                    val draw: ((Stroke, Boolean) -> Unit)? = if (view.phase == SketchPhase.PERFORM &&
                        view.linesLeft != 0
                    ) {
                        { stroke, _ -> play.send(SketchAction.Draw(stroke)) }
                    } else {
                        null
                    }
                    DrawingBoard(view.strokes, onStroke = draw)
                }
                Note(play.t("Ki találta ki?", "Who guessed it?"))
                val guessers = view.players.filter {
                    it.id != performer.id && (!teams || view.team(it) == view.team(performer))
                }
                PlayerChips(guessers, emptySet()) { play.send(SketchAction.Guessed(it)) }
                SecondaryButton(play.t("Senki", "Nobody")) { play.send(SketchAction.Guessed(null)) }
            }
        }
    }
}

@Composable
internal fun FakeArtistScreen(play: Play<FakeArtistAction, FakeArtistState>) {
    val view = play.view
    val card = view.card ?: return

    GameFrame(play = play, title = "${view.round}/${view.totalRounds}", end = FakeArtistAction.End) {
        when (view.phase) {
            FakePhase.PASS -> HandOver(view.peeker) { play.send(FakeArtistAction.Peek) }

            FakePhase.SECRET -> {
                val peeker = view.peeker
                val text = card.text[peeker.language]
                Note(text.substringBefore(':'))
                if (view.wordVisible) {
                    Headline(text.substringAfter(':').trim())
                    BadCardButton(card.text, peeker.language)
                } else {
                    Headline(peeker.t("🎭 Te vagy a hamis művész!", "🎭 You are the fake artist!"))
                }
                BigButton(peeker.t("Láttam, elrejtem", "Got it, hide"), onClick = {
                    play.send(FakeArtistAction.Hide)
                })
            }

            FakePhase.DRAW -> {
                Headline(view.artist.name)
                Note(
                    "${shared(view.players, play.language) { card.text[it].substringBefore(':') }} · " +
                        play.t("húzz egyetlen vonalat!", "draw a single line!"),
                )
                DrawingBoard(view.strokes, ink = view.strokes.size % view.players.size) { stroke, _ ->
                    play.send(FakeArtistAction.Draw(stroke))
                }
            }

            FakePhase.VOTE -> {
                DrawingBoard(view.strokes)
                Headline(play.t("Ki a hamis művész?", "Who is the fake?"))
                PlayerChips(view.players, emptySet()) { play.send(FakeArtistAction.Accuse(it)) }
            }

            FakePhase.GUESS -> {
                DrawingBoard(view.strokes)
                Headline(play.t("Lebukott: ${view.accused?.name}!", "Caught: ${view.accused?.name}!"))
                Note(play.t("Utolsó esély: mit rajzoltunk?", "Last chance: what did we draw?"))
                BigButton(play.t("Eltalálta", "Guessed it"), onClick = { play.send(FakeArtistAction.Guess(true)) })
                SecondaryButton(play.t("Nem találta el", "Missed")) { play.send(FakeArtistAction.Guess(false)) }
            }

            FakePhase.RESULT -> {
                DrawingBoard(view.strokes)
                Headline("🎭 ${view.players.firstOrNull { it.id == view.fake }?.name}")
                Note(shared(view.players, play.language) { card.text[it] })
                BadCardButton(card.text, play.language)
                Note(
                    if (view.fakeWon) {
                        play.t("A hamis művész nyert!", "The fake wins!")
                    } else {
                        play.t("A művészek nyertek!", "The artists win!")
                    },
                )
                BigButton(play.t("Következő", "Next"), onClick = { play.send(FakeArtistAction.Next) })
            }
        }
    }
}
