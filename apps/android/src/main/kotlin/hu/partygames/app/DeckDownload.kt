package hu.partygames.app

import android.content.Context
import hu.partygames.ui.app.CLOUD_SERVER
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI

// A free server may be asleep and takes about a minute to wake; nobody is waiting for this.
private const val TIMEOUT_MS = 90_000
private const val MAX_BYTES = 1_000_000
private const val FOLDER = "decks-"

/** Always the app's own cloud server: a server on somebody's laptop must not change the decks. */
private fun download(file: String): ByteArray? = try {
    val connection = URI("https://$CLOUD_SERVER/decks/v1/$file").toURL().openConnection() as HttpURLConnection
    connection.connectTimeout = TIMEOUT_MS
    connection.readTimeout = TIMEOUT_MS
    if (connection.responseCode != HttpURLConnection.HTTP_OK || connection.contentLength > MAX_BYTES) {
        null
    } else {
        connection.inputStream.use { it.readBytes() }.takeIf { it.size <= MAX_BYTES }
    }
} catch (@Suppress("SwallowedException") e: IOException) {
    null
}

internal fun deckUpdates(context: Context): DeckUpdates {
    // Named after the install time, so decks fetched for an older version are dropped.
    val installed = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
    val folder = File(context.filesDir, "$FOLDER$installed")
    context.filesDir.listFiles { file -> file.name.startsWith(FOLDER) && file != folder }
        ?.forEach { it.deleteRecursively() }
    return DeckUpdates(
        cache = folder,
        bundled = { name -> context.assets.open("decks/$name").use { it.readBytes() } },
        fetch = ::download,
    )
}
