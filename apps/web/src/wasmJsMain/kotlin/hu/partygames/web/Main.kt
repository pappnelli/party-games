@file:OptIn(ExperimentalWasmJsInterop::class, ExperimentalComposeUiApi::class)

package hu.partygames.web

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.ExperimentalComposeUiApi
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

fun main() {
    val decks = mutableMapOf<String, List<Card>>()
    fetchDecks({ name, text -> decks[name] = Decks.parse(text) }) { complete -> start(decks.takeIf { complete }) }
}

/** @param decks null if the server gave none; then the browser can only join rooms, where cards come with them. */
private fun start(decks: Map<String, List<Card>>?) {
    val language = if (browserLanguage().startsWith("hu")) Language.HU else Language.EN
    val controller = AppController(language) { decks?.get(it).orEmpty() }
    load(STORAGE_KEY)?.let(SavedSetup::decode)?.let(controller::restore)
    controller.openBrowser(
        address = if (secure()) "wss://${host()}" else host(),
        room = roomParameter(),
        screenOnly = path().trimEnd('/').endsWith("/tv"),
        onlineOnly = decks == null,
    )
    followSharedLinks(controller)

    prepareDevice()
    ComposeViewport(viewportContainerId = "app") {
        LaunchedEffect(Unit) {
            snapshotFlow { controller.snapshot().encode() }.collect { store(STORAGE_KEY, it) }
        }
        LaunchedEffect(Unit) { followBackButton(controller) }
        BrowserApp(controller, WebPlatform)
    }
}
