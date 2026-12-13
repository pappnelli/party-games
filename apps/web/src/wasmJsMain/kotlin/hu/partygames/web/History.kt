@file:OptIn(ExperimentalWasmJsInterop::class)

package hu.partygames.web

import androidx.compose.runtime.snapshotFlow
import hu.partygames.ui.app.AppController
import hu.partygames.ui.app.Screen

private fun pushEntry(): Unit = js("window.history.pushState(null, '')")

private fun onBack(action: () -> Unit): Unit = js("window.addEventListener('popstate', () => action())")

/**
 * Makes the browser's back button (and the back swipe of a phone) go back inside the app: while the app
 * is away from the home screen there is one entry in the history that "back" can use up.
 */
internal suspend fun followBackButton(controller: AppController) {
    var guarded = false

    fun guard() {
        if (!guarded && controller.screen != Screen.HOME) {
            pushEntry()
            guarded = true
        }
    }
    onBack {
        guarded = false
        controller.back()
        guard()
    }
    snapshotFlow { controller.screen }.collect { guard() }
}
