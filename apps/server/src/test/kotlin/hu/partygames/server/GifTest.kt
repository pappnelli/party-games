package hu.partygames.server

import hu.partygames.games.online.table.INK_RGB
import hu.partygames.games.online.table.Ink
import hu.partygames.games.online.table.gifOf
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GifTest {
    private fun frames(bytes: ByteArray) = ImageIO.createImageInputStream(ByteArrayInputStream(bytes)).use { input ->
        val reader = ImageIO.getImageReaders(input).next()
        reader.input = input
        (0 until reader.getNumImages(true)).map { reader.read(it) }
    }

    @Test
    fun aBusyDrawingDecodes() {
        val random = Random(1)
        // Enough scribble to fill the code table of the compression several times.
        val lines = List(40) { line -> Ink(List(200) { random.nextInt(1001) }, line % INK_RGB.size) }
        val frames = frames(gifOf(lines))
        assertTrue(frames.size > 20)
        assertEquals(360, frames.last().width)
    }

    @Test
    fun aLineEndsUpWhereItWasDrawnInItsColour() {
        val last = frames(gifOf(listOf(Ink(listOf(0, 500, 1000, 500), color = 2)))).last()
        assertEquals(INK_RGB[2], last.getRGB(180, 179) and 0xFFFFFF)
        assertEquals(0xFFFFFF, last.getRGB(180, 20) and 0xFFFFFF)
    }
}
