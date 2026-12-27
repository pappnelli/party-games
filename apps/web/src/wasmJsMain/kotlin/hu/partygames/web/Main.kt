@file:OptIn(ExperimentalWasmJsInterop::class, ExperimentalComposeUiApi::class)

package hu.partygames.web

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.window.ComposeViewport
import hu.partygames.core.content.Card
import hu.partygames.core.content.Decks
import hu.partygames.core.model.Language
import hu.partygames.core.model.SavedSetup
import hu.partygames.ui.app.AppController
import hu.partygames.ui.app.BrowserApp

private const val STORAGE_KEY = "partygames"

private fun host(): String = js("window.location.host")

private fun secure(): Boolean = js("window.location.protocol === 'https:'")

private fun path(): String = js("window.location.pathname")

private fun roomParameter(): String = js("new URLSearchParams(window.location.search).get('room') || ''")

private fun browserLanguage(): String = js("navigator.language || 'en'")

private fun load(key: String): String? = js("window.localStorage.getItem(key)")

private fun store(key: String, value: String): Unit = js("window.localStorage.setItem(key, value)")

// The server's copy of the decks; all of them or none.
private fun fetchDecks(onDeck: (String, String) -> Unit, onDone: (Boolean) -> Unit): Unit = js(
    """{
    const get = file => fetch('/decks/v1/' + file).then(r => { if (!r.ok) throw new Error(file); return r.text(); });
    get('index.json')
        .then(index => Promise.all(Object.keys(JSON.parse(index)).map(
            name => get(name + '.json').then(text => onDeck(name, text)))))
        .then(() => onDone(true), () => onDone(false));
    }""",
)

/** Shows [content] once the emoji font is ready to stand in for the letters the other fonts lack. */
@Composable
private fun WithEmojis(font: ByteArray?, content: @Composable () -> Unit) {
    val resolver = LocalFontFamilyResolver.current
    var ready by remember { mutableStateOf(font == null) }
    LaunchedEffect(resolver) {
        if (font != null) resolver.preload(FontFamily(Font("NotoColorEmoji", font)))
        ready = true
    }
    if (ready) content()
}

fun main() {
    val decks = mutableMapOf<String, List<Card>>()
    fetchEmojiFont { emojis ->
        fetchDecks({ name, text -> decks[name] = Decks.parse(text) }) { complete ->
            start(decks.takeIf { complete }, emojis)
        }
    }
}

/** @param decks null if the server gave none; then the browser can only join rooms, where cards come with them. */
private fun start(decks: Map<String, List<Card>>?, emojis: ByteArray?) {
    val language = if (browserLanguage().startsWith("hu")) Language.HU else Language.EN
    val controller = AppController(language) { decks?.get(it).orEmpty() }
    val saved = load(STORAGE_KEY)
    if (saved == null) controller.firstRun() else SavedSetup.decode(saved)?.let(controller::restore)
    controller.openBrowser(
        address = if (secure()) "wss://${host()}" else host(),
        room = roomParameter(),
        screenOnly = path().trimEnd('/').endsWith("/tv"),
        onlineOnly = decks == null,
    )
    followSharedLinks(controller)
    onKeys(controller.keys::press)

    prepareDevice()
    ComposeViewport(viewportContainerId = "app") {
        LaunchedEffect(Unit) {
            snapshotFlow { controller.snapshot().encode() }.collect { store(STORAGE_KEY, it) }
        }
        LaunchedEffect(Unit) { followBackButton(controller) }
        WithEmojis(emojis) { BrowserApp(controller, WebPlatform) }
    }
}
