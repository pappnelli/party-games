package hu.partygames.web

import org.khronos.webgl.Int8Array
import org.khronos.webgl.get

private fun fetchBytes(url: String, onDone: (Int8Array?) -> Unit): Unit = js(
    """{
    fetch(url).then(r => { if (!r.ok) throw new Error(url); return r.arrayBuffer(); })
        .then(buffer => onDone(new Int8Array(buffer)), () => onDone(null));
    }""",
)

/**
 * The emojis of the app as a font of its own, so that they are there with the first screen. Null if it did
 * not come; then the emojis arrive later from the font server, as any other missing letter does.
 */
internal fun fetchEmojiFont(onDone: (ByteArray?) -> Unit) = fetchBytes("/emoji.ttf") { bytes ->
    onDone(bytes?.let { all -> ByteArray(all.length) { all[it] } })
}
