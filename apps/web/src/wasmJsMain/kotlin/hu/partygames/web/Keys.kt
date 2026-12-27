@file:OptIn(ExperimentalWasmJsInterop::class)

package hu.partygames.web

// Compose draws its own text fields, so only the app knows whether somebody is typing.
internal fun onKeys(press: (String) -> Unit): Unit = js(
    """{
    window.addEventListener('keydown', e => {
        if (e.key === '/' || e.key === '?') { e.preventDefault(); press(e.key); }
    });
    }""",
)
