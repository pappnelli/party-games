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

private const val STORAGE_KEY = "partygames"

private fun host(): String = js("window.location.host")

private fun secure(): Boolean = js("window.location.protocol === 'https:'")

private fun path(): String = js("window.location.pathname")

private fun roomParameter(): String = js("new URLSearchParams(window.location.search).get('room') || ''")

private fun browserLanguage(): String = js("navigator.language || 'en'")

private fun load(key: String): String? = js("window.localStorage.getItem(key)")

private fun store(key: String, value: String): Unit = js("window.localStorage.setItem(key, value)")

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
        BrowserApp(controller)
    }
}
