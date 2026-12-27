package hu.partygames.ui.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The two keys the wide browser adds: "/" to search and "?" for what the keys do. */
class BrowserKeys {
    var searchAsked by mutableIntStateOf(0)
        private set
    var help by mutableStateOf(false)

    /** The search box has the cursor, so "/" and "?" are letters. */
    var typing = false

    fun press(key: String) {
        if (typing) return
        when (key) {
            "/" -> searchAsked++
            "?" -> help = !help
        }
    }
}
