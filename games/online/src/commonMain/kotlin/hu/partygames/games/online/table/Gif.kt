package hu.partygames.games.online.table

/** The colours of the pens as 0xRRGGBB; screens and saved pictures use the same ones. */
val INK_RGB = listOf(
    0x111111, 0xD6336C, 0x1C7ED6, 0x2F9E44, 0xE8590C, 0x7048E8, 0x0C8599, 0x9C6B1F, 0x868E96, 0xC2255C,
)

private const val SIZE = 360
private const val PEN = 4
private const val FRAMES = 60
private const val DELAY = 8
private const val LAST_DELAY = 250

/** Sixteen colours in the table: white, the pens, and padding. */
private const val COLOUR_BITS = 4
private const val COLOURS = 1 shl COLOUR_BITS
private const val MAX_CODE = 4096
private const val BLOCK = 255

/** The side of the square GIFs, in pixels. */
const val GIF_SIZE = SIZE

/** One part of an animation: a drawing that draws itself, or a finished card to look at for a while. */
sealed interface GifPart {
    data class Sketch(val lines: List<Ink>) : GifPart

    /** [ink] is row by row, [GIF_SIZE] squared long: true where the text is. */
    class Card(val ink: BooleanArray) : GifPart
}

/** The drawing as an endlessly repeating GIF that draws itself line by line. */
fun gifOf(lines: List<Ink>): ByteArray = gifOfParts(listOf(GifPart.Sketch(lines)))

/** The parts after one another in one endlessly repeating GIF. */
fun gifOfParts(parts: List<GifPart>): ByteArray {
    val out = Bytes()
    "GIF89a".forEach { out.byte(it.code) }
    out.short(SIZE)
    out.short(SIZE)
    // A global colour table of 16 entries; the background is its first one.
    out.byte(0xF0 or (COLOUR_BITS - 1))
    out.byte(0)
    out.byte(0)
    (listOf(0xFFFFFF) + INK_RGB + List(COLOURS - 1 - INK_RGB.size) { 0 }).forEach { colour ->
        out.byte(colour shr 16)
        out.byte(colour shr 8)
        out.byte(colour)
    }
    // Loop for ever.
    out.byte(0x21)
    out.byte(0xFF)
    out.byte(11)
    "NETSCAPE2.0".forEach { out.byte(it.code) }
    listOf(3, 1, 0, 0, 0).forEach(out::byte)
    parts.forEach { part ->
        when (part) {
            is GifPart.Sketch -> paint(part.lines) { pixels, delay -> frame(out, pixels, delay) }

            // The first pen of the table is black.
            is GifPart.Card -> frame(out, ByteArray(SIZE * SIZE) { if (part.ink[it]) 1 else 0 }, LAST_DELAY)
        }
    }
    out.byte(0x3B)
    return out.toByteArray()
}

/** Draws piece by piece and hands over the sheet about [FRAMES] times, the finished one last. */
private fun paint(lines: List<Ink>, frame: (ByteArray, Int) -> Unit) {
    val pixels = ByteArray(SIZE * SIZE)
    val pieces = lines.flatMap { line ->
        val points = line.points.chunked(2).map { (x, y) -> x * (SIZE - 1) / 1000 to y * (SIZE - 1) / 1000 }
        val colour = (line.color.mod(INK_COUNT) + 1).toByte()
        if (points.size == 1) {
            listOf(Triple(points[0], points[0], colour))
        } else {
            points.zipWithNext { from, to -> Triple(from, to, colour) }
        }
    }
    val every = maxOf(1, pieces.size / FRAMES)
    pieces.forEachIndexed { index, (from, to, colour) ->
        segment(pixels, from, to, colour)
        if ((index + 1) % every == 0 && index < pieces.lastIndex) frame(pixels, DELAY)
    }
    frame(pixels, LAST_DELAY)
}

private fun segment(pixels: ByteArray, from: Pair<Int, Int>, to: Pair<Int, Int>, colour: Byte) {
    val steps = maxOf(1, maxOf(kotlin.math.abs(to.first - from.first), kotlin.math.abs(to.second - from.second)))
    for (step in 0..steps) {
        val x = from.first + (to.first - from.first) * step / steps
        val y = from.second + (to.second - from.second) * step / steps
        for (dy in -PEN / 2..PEN / 2) {
            for (dx in -PEN / 2..PEN / 2) {
                val px = x + dx
                val py = y + dy
                if (px in 0 until SIZE && py in 0 until SIZE) pixels[py * SIZE + px] = colour
            }
        }
    }
}

private fun frame(out: Bytes, pixels: ByteArray, delay: Int) {
    out.byte(0x21)
    out.byte(0xF9)
    out.byte(4)
    out.byte(0x04)
    out.short(delay)
    out.byte(0)
    out.byte(0)
    out.byte(0x2C)
    out.short(0)
    out.short(0)
    out.short(SIZE)
    out.short(SIZE)
    out.byte(0)
    out.byte(COLOUR_BITS)
    val data = compress(pixels)
    var at = 0
    while (at < data.size) {
        val length = minOf(BLOCK, data.size - at)
        out.byte(length)
        for (i in at until at + length) out.byte(data[i].toInt())
        at += length
    }
    out.byte(0)
}

/** The LZW variant GIF uses: codes of growing width, packed from the lowest bit up. */
private fun compress(pixels: ByteArray): ByteArray {
    val out = Bytes()
    val clear = COLOURS
    val end = clear + 1
    val table = HashMap<Int, Int>()
    var next = end + 1
    var width = COLOUR_BITS + 1
    var bits = 0
    var held = 0

    fun emit(code: Int) {
        bits = bits or (code shl held)
        held += width
        while (held >= 8) {
            out.byte(bits)
            bits = bits ushr 8
            held -= 8
        }
    }

    emit(clear)
    var current = pixels[0].toInt()
    for (i in 1 until pixels.size) {
        val pixel = pixels[i].toInt()
        val key = (current shl COLOUR_BITS) or pixel
        val known = table[key]
        if (known != null) {
            current = known
            continue
        }
        emit(current)
        if (next < MAX_CODE) {
            table[key] = next
            if (next == 1 shl width) width++
            next++
        } else {
            emit(clear)
            table.clear()
            next = end + 1
            width = COLOUR_BITS + 1
        }
        current = pixel
    }
    emit(current)
    emit(end)
    if (held > 0) out.byte(bits)
    return out.toByteArray()
}

/** A growing byte array; the common library has none. */
private class Bytes {
    private var data = ByteArray(1024)
    private var size = 0

    fun byte(value: Int) {
        if (size == data.size) data = data.copyOf(size * 2)
        data[size++] = value.toByte()
    }

    fun short(value: Int) {
        byte(value)
        byte(value shr 8)
    }

    fun toByteArray() = data.copyOf(size)
}
