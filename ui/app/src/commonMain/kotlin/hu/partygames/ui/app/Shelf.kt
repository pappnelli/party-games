package hu.partygames.ui.app

import androidx.compose.runtime.staticCompositionLocalOf

/** How the main page lays out its games: the one family picked in the sidebar, if any, and how many abreast. */
internal data class Shelf(val family: GameFamily? = null, val columns: Int = 1)

internal val LocalShelf = staticCompositionLocalOf { Shelf() }
