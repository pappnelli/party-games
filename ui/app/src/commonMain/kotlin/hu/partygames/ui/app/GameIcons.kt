package hu.partygames.ui.app

private val Icons = mapOf(
    "spinner" to "spiral",
    "never-have-i-ever" to "hand-palm",
    "most-likely" to "hand-pointing",
    "truth-or-dare" to "question",
    "paranoia" to "eye",
    "provocateur" to "megaphone",
    "bomb" to "bomb",
    "five-seconds" to "timer",
    "categories" to "list-plus",
    "heads-up" to "crown",
    "fastest-hand" to "lightning",
    "chameleon" to "ghost",
    "lifeboat" to "lifebuoy",
    "insider" to "magnifying-glass",
    "spy" to "detective",
    "murderer" to "knife",
    "alibi" to "scales",
    "one-night" to "moon-stars",
    "frequency" to "gauge",
    "who-said-it" to "chat-circle-dots",
    "two-truths" to "mask-happy",
    "would-you-rather" to "toggle-right",
    "song-association" to "microphone-stage",
    "hum" to "music-notes",
    "emoji" to "smiley",
    "quick-sketch" to "pencil-simple",
    "air-draw" to "paint-brush",
    "activity" to "hand-waving",
    "fake-artist" to "pencil-simple-line",
    "speed-friending" to "handshake",
    "kings-cup" to "crown-simple",
    "bus" to "bus",
    "horse-race" to "horse",
    "party-board" to "path",
)

/** The sign of a game; a family's sign stands in for games without one of their own. */
internal fun gameIcon(game: GameEntry<*, *, *>): String = Icons[game.id] ?: game.family.icon

/** The same for a game of several phones, known only by its id. */
internal fun onlineIcon(id: String): String = Icons[id] ?: "globe-simple"
