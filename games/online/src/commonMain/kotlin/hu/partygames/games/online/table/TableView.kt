package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.GameView
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.games.quick.Stimulus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** What a player is asked to do. Whatever it is, the reply is a list of strings. */
@Serializable
sealed interface Task {
    /** Fill in text fields; the reply holds one entry per field. [optional] fields may stay empty. */
    @Serializable
    @SerialName("write")
    data class Write(
        val fields: List<LocalizedText>,
        val maxLength: Int = 80,
        val optional: Boolean = false,
        /** The answer may be said aloud; the reply is then [SPOKEN]. */
        val spoken: Boolean = false,
    ) : Task

    /** Choose [count] of the options; the reply holds their indices. */
    @Serializable
    @SerialName("pick")
    data class Pick(val options: List<LocalizedText>, val count: Int = 1) : Task

    /** A number from [min] to [max]. */
    @Serializable
    @SerialName("rate")
    data class Rate(val min: Int, val max: Int) : Task

    /** Tap a cell of the colour grid; the reply is its index. */
    @Serializable
    @SerialName("colour")
    data class Colour(val grid: ColourGrid) : Task

    /** Press as soon as the server's clock passes [goAt]. */
    @Serializable
    @SerialName("buzz")
    data class Buzz(
        val goAt: Long,
        /** With pictures the round is about them: one comes every [beat] and the last one fits [ask]. */
        val ask: LocalizedText? = null,
        val pictures: List<Stimulus> = emptyList(),
        val beat: Long = 0,
        /** Which picture comes at [goAt]; the later ones follow it. */
        val fits: Int = 0,
    ) : Task

    /**
     * A sheet to draw on. [lines] is how many lines it may hold, [ink] the forced colour, and with [live]
     * a line is sent while it is being drawn.
     */
    @Serializable
    @SerialName("draw")
    data class Draw(
        val drawn: List<Ink>,
        val lines: Int = 300,
        val ink: Int? = null,
        val live: Boolean = false,
        /** Drawn in front of the camera where the device can. */
        val air: Boolean = false,
    ) : Task

    /** A bingo card; a reply is ["cell", index, person] or ["answer", request, "yes" or "no"]. */
    @Serializable
    @SerialName("bingo")
    data class Bingo(val cells: List<BingoCell>, val people: List<String>, val requests: List<LocalizedText>) : Task

    /**
     * Up to [count] pictures, sent as base64 JPEG; with [camera] one can be taken now. After [seconds] the
     * reply is [SKIP].
     */
    @Serializable
    @SerialName("photo")
    data class Photo(val count: Int, val camera: Boolean = false, val seconds: Int? = null) : Task

    /** Tap a playable card of the hand (the reply is its move) or a button (the reply is "a" and its index). */
    @Serializable
    @SerialName("play")
    data class Play(val actions: List<LocalizedText>) : Task

    companion object {
        const val SKIP = "skip"
    }
}

@Serializable
data class BingoCell(val text: LocalizedText, val signedBy: String? = null, val asked: String? = null)

/** @param target the cell to describe or the answer; null for those who must not see it. */
@Serializable
data class ColourGrid(
    val columns: Int,
    val rows: Int,
    val labels: Boolean,
    val target: Int? = null,
    /** Names of the players who chose each cell. */
    val marks: Map<Int, String> = emptyMap(),
    /** The target is also shown large: for the one who has to describe it. */
    val single: Boolean = false,
)

/** The reply of a player who said the answer instead of typing it. */
const val SPOKEN = "(spoken)"

/**
 * A playing card as it is shown.
 *
 * @param tint 0: the usual colour; 1 red, 2 yellow, 3 green, 4 blue.
 * @param move what to send to play it; null if it cannot be played now.
 */
@Serializable
data class Face(
    val label: LocalizedText,
    val tint: Int = 0,
    val move: String? = null,
    /** For cards with suits: the rank for the corners and the suit drawn in the middle. */
    val rank: LocalizedText? = null,
    val pip: String? = null,
    /** A court card's figure: 1 jack, 2 queen, 3 king. */
    val court: Int? = null,
)

/** A square of a board game; [pawns] are the initials of those standing on it. */
@Serializable
data class Square(
    val icon: String,
    val pawns: String = "",
    val current: Boolean = false,
    /** Which players stand here, by their place in the list of players. */
    val who: List<Int> = emptyList(),
)

/** The latest roll: what the die shows, and how many rolls there have been so far. */
@Serializable
data class Die(val value: Int, val number: Int)

/** A link of a finished chain: a sentence, or else a drawing. */
@Serializable
data class ChainLink(val sentence: String? = null, val art: List<Ink> = emptyList())

/** One line of the shared board. */
@Serializable
data class Line(val text: LocalizedText, val notes: List<LocalizedText> = emptyList(), val strong: Boolean = false)

@Serializable
data class TableView(
    override val players: List<Player>,
    val round: Int,
    val totalRounds: Int,
    /** Changes whenever the game moves on, so a screen knows when to clear what was typed. */
    val step: String,
    /** The big card everyone looks at. */
    val title: LocalizedText? = null,
    val info: LocalizedText? = null,
    /** Only ever filled in the view of the player it belongs to. */
    val secret: List<LocalizedText> = emptyList(),
    /** What the cards of the own hand do; shown under them, so that the cards stay in sight. */
    val help: List<LocalizedText> = emptyList(),
    val task: Task? = null,
    val expected: Set<PlayerId> = emptySet(),
    val done: Set<PlayerId> = emptySet(),
    /** Where the game stands; stays on screen while a player is choosing, unlike the board. */
    val status: LocalizedText? = null,
    val board: List<Line> = emptyList(),
    /** Buttons for whoever is at the screen, without asking whose turn it is to hold the phone. */
    val choices: List<LocalizedText> = emptyList(),
    val grid: ColourGrid? = null,
    /** The cards lying on the table. */
    val cards: List<Face> = emptyList(),
    /** Only ever filled in the view of the player who holds these cards. */
    val hand: List<Face> = emptyList(),
    val drawing: Drawing? = null,
    /** A board game's squares from start to finish. */
    val track: List<Square> = emptyList(),
    val die: Die? = null,
    /** A whole chain, once all of it has been shown, for saving. */
    val chain: List<ChainLink> = emptyList(),
    /** Pictures the players sent in; only in the shared view, so they travel once to each device. */
    val photos: List<String> = emptyList(),
    /** The typed texts on this view, for the translate button. */
    val typed: List<TypedText> = emptyList(),
    /** A countdown to show; at zero the screen sends what it has. */
    val seconds: Int? = null,
    /** Read aloud by a shared phone or the big screen. */
    val narration: LocalizedText? = null,
    /** The task is shown at once, without asking to pass the phone: everyone else has their eyes shut. */
    val direct: Boolean = false,
    /** Nothing to do here: a shared screen moves on by itself after this many seconds. */
    val pause: Int? = null,
    /** A hidden fuse, only in the holder's view: at this time their screen answers that it went off. */
    val fuseAt: Long? = null,
    override val scores: Map<PlayerId, Int> = emptyMap(),
    override val teamScore: Int? = null,
    override val finished: Boolean = false,
) : GameView {
    /** Nobody is being waited for, so the host moves the game on. */
    val resting: Boolean get() = expected.isEmpty()
}

@Serializable
sealed interface TableAction {
    /** @param at when the player pressed, on the server's clock; only buzzers care. */
    @Serializable
    @SerialName("send")
    data class Send(val player: PlayerId, val values: List<String>, val at: Long = 0) : TableAction

    /** The host moves on without those who are still thinking. */
    @Serializable
    @SerialName("close")
    data object Close : TableAction

    @Serializable
    @SerialName("next")
    data object Next : TableAction

    @Serializable
    @SerialName("end")
    data object End : TableAction
}

val TableAction.actor: PlayerId?
    get() = (this as? TableAction.Send)?.player

fun text(hu: String, en: String) = LocalizedText(hu, en)

/** Something a player typed, or a name: the same in every language. */
fun same(value: String) = LocalizedText(value, value)
