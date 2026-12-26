package hu.partygames.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import hu.partygames.games.drawing.SketchAction
import hu.partygames.games.drawing.SketchPhase
import hu.partygames.games.drawing.SketchState
import hu.partygames.games.drawing.Stroke
import hu.partygames.games.drawing.Technique
import hu.partygames.ui.designsystem.Accents
import hu.partygames.ui.designsystem.BigButton
import hu.partygames.ui.designsystem.IconGrad
import hu.partygames.ui.designsystem.NightInks
import hu.partygames.ui.designsystem.SecretWord
import hu.partygames.ui.designsystem.Shout
import hu.partygames.ui.designsystem.SwatchRow
import hu.partygames.ui.designsystem.WayTiles

private const val PEN_CHOICES = 5

private fun Technique.title(play: Play<*, *>): String = when (this) {
    Technique.DRAW -> play.t("Rajzold le!", "Draw it!")
    Technique.MIME -> play.t("Mutogasd el!", "Mime it!")
    Technique.DESCRIBE -> play.t("Írd körül!", "Describe it!")
    Technique.AIR -> play.t("Rajzold a levegőbe!", "Draw it in the air!")
}

private val Technique.icon: String
    get() = when (this) {
        Technique.DRAW -> "paint-brush"
        Technique.MIME -> "hand-waving"
        Technique.DESCRIBE -> "chat-circle-dots"
        Technique.AIR -> "hand-pointing"
    }

@Composable
internal fun SketchScreen(play: Play<SketchAction, SketchState>) {
    val view = play.view
    view.card ?: return
    val performer = view.performer
    val team = if (view.teams) " · ${play.t("csapat", "team")} ${view.team(performer) + 1}" else ""
    val turn = "${view.turn + 1}/${view.totalTurns}$team"
    // Only what colour the next line is: the line itself carries it into the game.
    var ink by remember(view.turn) { mutableIntStateOf(0) }
    val (subtitle, tag) = when (view.phase) {
        SketchPhase.PASS, SketchPhase.SECRET -> play.t("felkészülés", "get ready") to "psst!"
        SketchPhase.PERFORM -> view.technique.title(play).removeSuffix("!") to "draw!"
        SketchPhase.JUDGE -> play.t("ki találta ki?", "who guessed?") to "time!"
    }

    GameFrame(
        play = play,
        title = gameName(play.language, turn),
        end = SketchAction.End,
        heading = deckHeading(subtitle, tag, turn),
        moment = turn,
        actions = { SketchButtons(play) },
    ) {
        when (view.phase) {
            SketchPhase.PASS -> HandOver(performer, Accents.yellow) { play.send(SketchAction.Show) }
            SketchPhase.SECRET -> Secret(play)
            SketchPhase.PERFORM, SketchPhase.JUDGE -> Performing(play, ink) { ink = it }
        }
    }
}

@Composable
private fun Secret(play: Play<SketchAction, SketchState>) {
    val view = play.view
    val card = view.card ?: return
    val performer = view.performer
    Shout(view.technique.icon, view.technique.title(play), Accents.yellow, IconGrad.YELLOW)
    SecretWord(performer.t("csak te látod", "only you see this"), card.text[performer.language], view.technique.icon)
    BadCardButton(card.text, performer.language)
    if (view.teams) {
        val ways = listOf(Technique.DRAW, Technique.MIME, Technique.DESCRIBE)
        WayTiles(
            listOf(
                Technique.DRAW.icon to performer.t("Rajz", "Draw"),
                Technique.MIME.icon to performer.t("Mutogatás", "Mime"),
                Technique.DESCRIBE.icon to performer.t("Körülírás", "Describe"),
            ),
            ways.indexOf(view.technique),
        )
        if (view.technique == Technique.DESCRIBE) {
            Centered(performer.t("A szó és a rokon szavai tilosak.", "The word and its relatives are banned."))
        }
    }
    view.linesLeft?.let {
        if (view.technique == Technique.DRAW) Centered(performer.t("Vonalak: $it", "Lines: $it"))
    }
}

/** The clock, the sheet where there is one, and then those who may have guessed. */
@Composable
private fun Performing(play: Play<SketchAction, SketchState>, ink: Int, choose: (Int) -> Unit) {
    val view = play.view
    val card = view.card ?: return
    val performer = view.performer
    val running = view.phase == SketchPhase.PERFORM
    val sheet = view.technique == Technique.DRAW || view.technique == Technique.AIR
    if (running) {
        // With a sheet to draw on the clock stays small.
        Countdown(view.seconds, view.turn, ring = Accents.yellow.takeUnless { sheet }) {
            play.send(SketchAction.TimeUp)
        }
    } else {
        Shout("hourglass", play.t("Lejárt az idő!", "Time is up!"), Accents.yellow, IconGrad.YELLOW)
        SecretWord(play.t("ez volt", "it was"), shared(view.players, play.language) { card.text[it] }, "eye")
        BadCardButton(card.text, play.language)
    }
    val draw: ((Stroke, Boolean) -> Unit)? = if (running && view.linesLeft != 0) {
        { stroke, _ -> play.send(SketchAction.Draw(stroke)) }
    } else {
        null
    }
    if (view.technique == Technique.AIR) {
        AirSheet(view.strokes, performer.language, ink = ink, night = true, onStroke = draw)
    }
    if (view.technique == Technique.DRAW) {
        view.linesLeft?.let { Centered(play.t("Még $it vonal", "$it lines left")) }
        DrawingBoard(view.strokes, ink = ink, night = true, onStroke = draw)
    }
    if (sheet && running) {
        SwatchRow(NightInks.take(PEN_CHOICES), ink, { performer.t("${it + 1}. szín", "Colour ${it + 1}") }, choose)
    }
    Centered(play.t("Ki találta ki?", "Who guessed it?"))
    val guessers = view.players.filter {
        it.id != performer.id && (!view.teams || view.team(it) == view.team(performer))
    }
    PlayerChips(guessers, emptySet()) { play.send(SketchAction.Guessed(it)) }
}

@Composable
private fun SketchButtons(play: Play<SketchAction, SketchState>) {
    val view = play.view
    when (view.phase) {
        SketchPhase.PASS -> Unit

        SketchPhase.SECRET -> BigButton(
            view.performer.t("Indulhat az idő", "Start the clock"),
            onClick = { play.send(SketchAction.Start) },
            accent = Accents.yellow,
            icon = "timer",
        )

        SketchPhase.PERFORM, SketchPhase.JUDGE -> SecondaryButton(play.t("Senki", "Nobody")) {
            play.send(SketchAction.Guessed(null))
        }
    }
}
