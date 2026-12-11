package hu.partygames.ui.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import hu.partygames.games.drawing.FakeArtistAction
import hu.partygames.games.drawing.FakeArtistState
import hu.partygames.games.drawing.FakePhase
import hu.partygames.games.drawing.Point
import hu.partygames.games.drawing.SketchAction
import hu.partygames.games.drawing.SketchPhase
import hu.partygames.games.drawing.SketchState
import hu.partygames.games.drawing.Stroke
import hu.partygames.games.drawing.Technique
import hu.partygames.ui.designsystem.BigButton

private val Inks = listOf(
    Color(0xFF111111), Color(0xFFD6336C), Color(0xFF1C7ED6), Color(0xFF2F9E44), Color(0xFFE8590C),
    Color(0xFF7048E8), Color(0xFF0C8599), Color(0xFF9C6B1F), Color(0xFF868E96), Color(0xFFC2255C),
)

/** A white sheet. With [onStroke] set, dragging a finger adds a line. */
@Composable
private fun DrawingBoard(strokes: List<Stroke>, ink: Int = 0, onStroke: ((Stroke) -> Unit)? = null) {
    val current = remember { mutableStateListOf<Point>() }
    val finish = rememberUpdatedState(onStroke)

    Canvas(
        Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(Color.White)
            .pointerInput(Unit) {
                fun point(at: Offset) = Point(
                    (at.x * 1000 / size.width).toInt().coerceIn(0, 1000),
                    (at.y * 1000 / size.height).toInt().coerceIn(0, 1000),
                )
                awaitEachGesture {
                    val down = awaitFirstDown()
                    if (finish.value == null) return@awaitEachGesture
                    // Consuming the touch keeps the page from scrolling while drawing.
                    down.consume()
                    current.clear()
                    current.add(point(down.position))
                    do {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                        val drawing = change != null && change.pressed
                        if (change != null && drawing) {
                            change.consume()
                            current.add(point(change.position))
                        }
                    } while (drawing)
                    finish.value?.invoke(Stroke(current.toList(), ink))
                    current.clear()
                }
            },
    ) {
        strokes.forEach { line(it.points, Inks[it.color % Inks.size]) }
        line(current, Inks[ink % Inks.size])
    }
}

private fun DrawScope.line(points: List<Point>, color: Color) {
    fun offset(point: Point) = Offset(point.x * size.width / 1000, point.y * size.height / 1000)
    val width = size.width / 80
    if (points.size == 1) drawCircle(color, width / 2, offset(points.first()))
    points.zipWithNext { from, to -> drawLine(color, offset(from), offset(to), width, StrokeCap.Round) }
}

private fun Technique.title(play: Play<*, *>): String = when (this) {
    Technique.DRAW -> play.t("🎨 Rajzold le!", "🎨 Draw it!")
    Technique.MIME -> play.t("🙆 Mutogasd el!", "🙆 Mime it!")
    Technique.DESCRIBE -> play.t("🗣 Írd körül!", "🗣 Describe it!")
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
                BilingualCard(listOf(performer), performer.language) { card.text[it] }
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
                    BilingualCard(view.players, play.language) { card.text[it] }
                }
                if (view.technique == Technique.DRAW) {
                    view.linesLeft?.let { Note("✏️ $it") }
                    val draw: ((Stroke) -> Unit)? = if (view.phase == SketchPhase.PERFORM && view.linesLeft != 0) {
                        { play.send(SketchAction.Draw(it)) }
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
                DrawingBoard(view.strokes, ink = view.strokes.size % view.players.size) {
                    play.send(FakeArtistAction.Draw(it))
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
