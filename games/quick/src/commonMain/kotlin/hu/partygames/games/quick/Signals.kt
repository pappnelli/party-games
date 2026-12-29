package hu.partygames.games.quick

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.Player
import kotlin.random.Random
import kotlinx.serialization.Serializable

/** What has to be true of a picture before the hands may strike. */
enum class SignalKind { CLASSIC, COLOUR_NAME, ALPHABET, PLUS_MINUS, SAD_FACE, ZERO, SUM, CAPITAL, INITIAL, MOUSE }

/**
 * One picture of the row. [tint] colours the text (0 red, 1 blue, 2 green, 3 yellow); [mouse] is the place
 * of the mouse in the maze, 0 being the cheese.
 */
@Serializable
data class Stimulus(val text: LocalizedText, val tint: Int? = null, val mouse: Int? = null)

/** The task of a round and its pictures; only the one at [fits] fits the task. */
data class Signal(
    val kind: SignalKind,
    val task: LocalizedText,
    val pictures: List<Stimulus>,
    val fits: Int = pictures.lastIndex,
)

/** How long one picture stays. */
const val PICTURE_MILLIS = 3_000L

/** How much longer a press still counts for the right picture. */
const val GRACE_MILLIS = 500L

private const val EASY = 0
private const val HARD = 2
private const val FEWEST = 2
private const val MOST = 6
private const val MOST_AFTER = 2

private typealias Both = LocalizedText

private fun plain(text: String, tint: Int? = null) = Stimulus(Both(text, text), tint)

private val Colours = listOf(Both("PIROS", "RED"), Both("KÉK", "BLUE"), Both("ZÖLD", "GREEN"), Both("SÁRGA", "YELLOW"))

private val Capitals = listOf(
    Both("Franciaország", "France") to Both("Párizs", "Paris"),
    Both("Olaszország", "Italy") to Both("Róma", "Rome"),
    Both("Spanyolország", "Spain") to Both("Madrid", "Madrid"),
    Both("Ausztria", "Austria") to Both("Bécs", "Vienna"),
    Both("Lengyelország", "Poland") to Both("Varsó", "Warsaw"),
    Both("Csehország", "Czechia") to Both("Prága", "Prague"),
    Both("Portugália", "Portugal") to Both("Lisszabon", "Lisbon"),
    Both("Görögország", "Greece") to Both("Athén", "Athens"),
    Both("Norvégia", "Norway") to Both("Oslo", "Oslo"),
    Both("Japán", "Japan") to Both("Tokió", "Tokyo"),
    Both("Egyiptom", "Egypt") to Both("Kairó", "Cairo"),
    Both("Kanada", "Canada") to Both("Ottawa", "Ottawa"),
)

private val HardCapitals = listOf(
    Both("Ausztrália", "Australia") to Both("Canberra", "Canberra"),
    Both("Törökország", "Turkey") to Both("Ankara", "Ankara"),
    Both("Brazília", "Brazil") to Both("Brazíliaváros", "Brasília"),
    Both("Marokkó", "Morocco") to Both("Rabat", "Rabat"),
    Both("Svájc", "Switzerland") to Both("Bern", "Bern"),
    Both("Új-Zéland", "New Zealand") to Both("Wellington", "Wellington"),
    Both("Peru", "Peru") to Both("Lima", "Lima"),
    Both("Finnország", "Finland") to Both("Helsinki", "Helsinki"),
)

/** A new round: any task but the last one, or the plain red and green. */
fun signal(players: List<Player>, level: Int, classic: Boolean, last: SignalKind?, random: Random): Signal {
    val kind = if (classic) {
        SignalKind.CLASSIC
    } else {
        SignalKind.entries.filter { it != last }.random(random)
    }
    if (kind == SignalKind.CLASSIC) return Signal(kind, Both("Csapj le a zöldre!", "Strike on green!"), emptyList())
    val count = random.nextInt(FEWEST, MOST + 1)
    val row = when (kind) {
        SignalKind.COLOUR_NAME -> colourName(count, random)
        SignalKind.ALPHABET -> alphabet(count, level, random)
        SignalKind.PLUS_MINUS -> plusMinus(count, level, random)
        SignalKind.SAD_FACE -> sadFace(count, level, random)
        SignalKind.ZERO -> zero(count, level, random)
        SignalKind.SUM -> sum(count, level, random)
        SignalKind.CAPITAL -> capital(count, level, random)
        SignalKind.INITIAL -> initial(players, count, random)
        else -> mouse(count, random)
    }
    // Counting down and the walk to the cheese end where they end; elsewhere the row goes on.
    val goesOn = kind != SignalKind.ZERO && kind != SignalKind.MOUSE
    return if (goesOn) row.followedBy(random.nextInt(MOST_AFTER + 1)) else row
}

/** The same pictures with up to [after] of the wrong ones moved behind the right one. */
private fun Signal.followedBy(after: Int): Signal {
    val wrong = pictures.dropLast(1)
    val moved = after.coerceAtMost(wrong.size - 1).coerceAtLeast(0)
    return copy(
        pictures = wrong.dropLast(moved) + pictures.last() + wrong.takeLast(moved),
        fits = wrong.size - moved,
    )
}

private fun colourName(count: Int, random: Random): Signal {
    fun picture(fits: Boolean): Stimulus {
        val word = random.nextInt(Colours.size)
        val tint = if (fits) word else (word + random.nextInt(1, Colours.size)) % Colours.size
        return Stimulus(Colours[word], tint)
    }
    val task = Both("Csapj le, ha a szó olyan színű, amit jelent!", "Strike when the word has the colour it names!")
    return Signal(SignalKind.COLOUR_NAME, task, List(count - 1) { picture(false) } + picture(true))
}

private fun alphabet(count: Int, level: Int, random: Random): Signal {
    val length = if (level == EASY) 3 else level + 3
    fun letters() = ('A'..'Z').shuffled(random).take(length).sorted()
    val wrong = List(count - 1) {
        val sorted = letters()
        // One swap of neighbours: the hardest kind of wrong order.
        val at = random.nextInt(length - 1)
        plain(sorted.toMutableList().apply { add(at, removeAt(at + 1)) }.joinToString("  "))
    }
    val task = Both("Csapj le, ha a betűk ábécérendben vannak!", "Strike when the letters are in order!")
    return Signal(SignalKind.ALPHABET, task, wrong + plain(letters().joinToString("  ")))
}

private fun plusMinus(count: Int, level: Int, random: Random): Signal {
    val length = 5 + level * 2
    fun row(plus: Int) = plain((List(plus) { "+" } + List(length - plus) { "−" }).shuffled(random).joinToString(" "))
    val wrong = List(count - 1) { row(random.nextInt(0, length / 2 + 1)) }
    val task = Both("Csapj le, ha több a plusz, mint a mínusz!", "Strike when there are more pluses than minuses!")
    return Signal(SignalKind.PLUS_MINUS, task, wrong + row(random.nextInt(length / 2 + 1, length + 1)))
}

private fun sadFace(count: Int, level: Int, random: Random): Signal {
    val length = 3 + level
    fun row(sad: Boolean): Stimulus {
        val faces = MutableList(length) { ":)" }
        if (sad) faces[random.nextInt(length)] = ":("
        return plain(faces.joinToString("  "))
    }
    val task = Both("Csapj le, ha van köztük szomorú!", "Strike when one of them is sad!")
    return Signal(SignalKind.SAD_FACE, task, List(count - 1) { row(false) } + row(true))
}

private fun zero(count: Int, level: Int, random: Random): Signal {
    // On the harder levels it does not go one by one, so it cannot be counted along.
    var value = 0
    val above = List(count - 1) {
        value += if (level == EASY) 1 else random.nextInt(1, level + 3)
        value
    }.reversed()
    val task = Both("Csapj le, amikor nullára ér!", "Strike when it gets to zero!")
    return Signal(SignalKind.ZERO, task, (above + 0).map { plain("$it") })
}

private fun sum(count: Int, level: Int, random: Random): Signal {
    val top = if (level == HARD) 30 else 10 + level * 5
    fun picture(fits: Boolean): Stimulus {
        val a = random.nextInt(2, top)
        val b = random.nextInt(2, top)
        val times = level == HARD && random.nextBoolean()
        val right = if (times) a % 9 * (b % 9) else a + b
        val shown = if (fits) right else right + listOf(-2, -1, 1, 2).random(random)
        return plain(if (times) "${a % 9} × ${b % 9} = $shown" else "$a + $b = $shown")
    }
    val task = Both("Csapj le, ha jó az eredmény!", "Strike when the answer is right!")
    return Signal(SignalKind.SUM, task, List(count - 1) { picture(false) } + picture(true))
}

private fun capital(count: Int, level: Int, random: Random): Signal {
    val pairs = if (level == EASY) Capitals else Capitals + HardCapitals
    val drawn = pairs.shuffled(random).take(count + 1)
    fun picture(country: LocalizedText, city: LocalizedText) =
        Stimulus(Both("${country.hu}\n${city.hu}", "${country.en}\n${city.en}"))
    val wrong = (0 until count - 1).map { picture(drawn[it].first, drawn[it + 1].second) }
    val task = Both("Csapj le, ha jó a főváros!", "Strike when the capital is right!")
    return Signal(SignalKind.CAPITAL, task, wrong + picture(drawn[count].first, drawn[count].second))
}

private fun initial(players: List<Player>, count: Int, random: Random): Signal {
    fun picture(fits: Boolean): Stimulus {
        val name = players.random(random).name
        val own = name.first().uppercaseChar()
        val letter = if (fits) own else ('A'..'Z').filter { it != own }.random(random)
        return plain("$name\n$letter")
    }
    val task = Both("Csapj le, ha a név ezzel a betűvel kezdődik!", "Strike when the name starts with that letter!")
    return Signal(SignalKind.INITIAL, task, List(count - 1) { picture(false) } + picture(true))
}
