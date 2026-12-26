package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import kotlin.random.Random

/** What can happen on a square of the party board. [amount] tells whether the number matters. */
enum class FieldKind(val code: String, val icon: String, val title: LocalizedText, val amount: Boolean = false) {
    REST("rest", "coffee", text("Pihenő", "Rest")),
    DRINK("drink", "beer-stein", text("Igyál", "Drink"), amount = true),
    GIVE("give", "hand-pointing", text("Ossz ki kortyot", "Hand out sips"), amount = true),
    ALL("all", "cheers", text("Mindenki iszik", "Everybody drinks")),
    FORWARD("forward", "fast-forward", text("Lépj előre", "Go forward"), amount = true),
    BACK("back", "rewind", text("Lépj vissza", "Go back"), amount = true),
    SKIP("skip", "bed", text("Egyszer kimaradsz", "Miss a turn")),
    AGAIN("again", "dice-five", text("Dobj újra", "Roll again")),
    TASK("task", "star", text("Saját feladat", "Your own dare")),
    CARD("card", "cards", text("Feladatkártya", "Dare card")),
    GAME("game", "game-controller", text("Mini-játék", "Mini game")),
}

/** A square between start and finish. [words] is the dare of a task square. */
data class Field(val kind: FieldKind, val amount: Int = 1, val words: String = "")

/** A board as one line of text, so that it travels and is saved like any other house rule. */
object BoardCode {
    const val MAX_FIELDS = 48
    const val MAX_WORDS = 80
    const val MAX_AMOUNT = 5

    fun encode(fields: List<Field>): String = fields.take(MAX_FIELDS).joinToString(";") {
        "${it.kind.code}:${it.amount}:${it.words.replace(';', ',').take(MAX_WORDS)}"
    }

    fun decode(code: String): List<Field> = code.split(';').mapNotNull(::field).take(MAX_FIELDS)

    private fun field(part: String): Field? {
        val pieces = part.split(':', limit = 3)
        val kind = FieldKind.entries.firstOrNull { it.code == pieces[0] }
        return kind?.let {
            val amount = pieces.getOrNull(1)?.toIntOrNull()?.coerceIn(1, MAX_AMOUNT) ?: 1
            Field(it, amount, pieces.getOrNull(2).orEmpty().take(MAX_WORDS))
        }
    }
}

/** Out of every eleven squares of a ready-made board. */
private val Pattern = listOf(
    Field(FieldKind.DRINK),
    Field(FieldKind.CARD),
    Field(FieldKind.GAME),
    Field(FieldKind.GIVE, 2),
    Field(FieldKind.CARD),
    Field(FieldKind.FORWARD, 2),
    Field(FieldKind.DRINK, 2),
    Field(FieldKind.GAME),
    Field(FieldKind.BACK, 3),
    Field(FieldKind.ALL),
    Field(FieldKind.AGAIN),
    Field(FieldKind.SKIP),
    Field(FieldKind.REST),
)

/** A shuffled ready-made board with [size] squares between start and finish. */
fun presetBoard(size: Int, random: Random): List<Field> = List(size) { Pattern[it % Pattern.size] }.shuffled(random)
