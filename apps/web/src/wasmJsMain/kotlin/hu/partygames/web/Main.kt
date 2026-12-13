@file:OptIn(ExperimentalWasmJsInterop::class, ExperimentalComposeUiApi::class)

package hu.partygames.web

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import hu.partygames.core.model.Language
import hu.partygames.core.model.SavedSetup
import hu.partygames.ui.app.AppController
import hu.partygames.ui.app.BrowserApp
import hu.partygames.ui.app.PartyPlatform
import hu.partygames.ui.app.PhotoSource
import kotlin.io.encoding.Base64

private const val STORAGE_KEY = "partygames"

private fun host(): String = js("window.location.host")

private fun secure(): Boolean = js("window.location.protocol === 'https:'")

private fun path(): String = js("window.location.pathname")

private fun roomParameter(): String = js("new URLSearchParams(window.location.search).get('room') || ''")

private fun browserLanguage(): String = js("navigator.language || 'en'")

private fun load(key: String): String? = js("window.localStorage.getItem(key)")

private fun store(key: String, value: String): Unit = js("window.localStorage.setItem(key, value)")

private fun download(url: String, name: String): Unit =
    js("{ const a = document.createElement('a'); a.href = url; a.download = name; a.click(); }")

// Browsers only offer a clipboard to secure pages.
private fun copy(text: String): Unit = js("{ if (navigator.clipboard) navigator.clipboard.writeText(text); }")

// The browser's own file chooser; on a phone it offers the camera too. The picture is redrawn small,
// which also drops what the camera stored beside it.
private fun choosePicture(camera: Boolean, onPhoto: (String) -> Unit): Unit = js(
    """{
    const input = document.createElement('input');
    input.type = 'file';
    input.accept = 'image/*';
    if (camera) input.capture = 'environment';
    input.onchange = async () => {
        const file = input.files[0];
        if (!file) return;
        const picture = await createImageBitmap(file, { imageOrientation: 'from-image' });
        const scale = Math.min(1, 560 / Math.max(picture.width, picture.height));
        const canvas = document.createElement('canvas');
        canvas.width = Math.max(1, Math.round(picture.width * scale));
        canvas.height = Math.max(1, Math.round(picture.height * scale));
        canvas.getContext('2d').drawImage(picture, 0, 0, canvas.width, canvas.height);
        let data = canvas.toDataURL('image/jpeg', 0.7);
        if (data.length > 120000) data = canvas.toDataURL('image/jpeg', 0.45);
        onPhoto(data.substring(data.indexOf(',') + 1));
    };
    input.click();
    }""",
)

private object BrowserPhotos : PhotoSource {
    override fun pick(onPhoto: (String) -> Unit) = choosePicture(false, onPhoto)

    override fun take(onPhoto: (String) -> Unit) = choosePicture(true, onPhoto)
}

/** What a browser can do of a phone's jobs: saving a file and copying a text. */
private object WebPlatform : PartyPlatform {
    override val photos: PhotoSource = BrowserPhotos

    override fun shareText(text: String) = copy(text)

    override fun shareFile(bytes: ByteArray, name: String, mime: String) =
        download("data:$mime;base64,${Base64.encode(bytes)}", name)
}

fun main() {
    val language = if (browserLanguage().startsWith("hu")) Language.HU else Language.EN
    // The browser only joins rooms, so it needs no decks: the cards come from the server.
    val controller = AppController(language) { emptyList() }
    load(STORAGE_KEY)?.let(SavedSetup::decode)?.let(controller::restore)
    controller.openBrowser(
        address = if (secure()) "wss://${host()}" else host(),
        room = roomParameter(),
        screenOnly = path().trimEnd('/').endsWith("/tv"),
    )

    ComposeViewport(viewportContainerId = "app") {
        LaunchedEffect(Unit) {
            snapshotFlow { controller.snapshot().encode() }.collect { store(STORAGE_KEY, it) }
        }
        BrowserApp(controller, WebPlatform)
    }
}
