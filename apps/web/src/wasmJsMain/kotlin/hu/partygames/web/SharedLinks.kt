@file:OptIn(ExperimentalWasmJsInterop::class)

package hu.partygames.web

import hu.partygames.ui.app.AppController

// Takes what follows '#' out of the address, so that a reload does not offer it again.
private fun takeFragment(): String = js(
    """{
    const fragment = window.location.hash;
    if (fragment) window.history.replaceState(window.history.state, '', window.location.pathname + window.location.search);
    return fragment;
    }""",
)

private fun onFragment(listener: () -> Unit): Unit = js("window.addEventListener('hashchange', listener)")

/** Offers what a shared link carries, both when the page opens and when the address changes later. */
internal fun followSharedLinks(controller: AppController) {
    controller.offer(takeFragment())
    onFragment { controller.offer(takeFragment()) }
}
