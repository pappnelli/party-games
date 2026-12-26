package hu.partygames.ui.app.twists

import hu.partygames.core.content.LocalizedText

/** What a twist adds to an evening; [icon] is the name of its icon. */
enum class TwistKind(val icon: String, val label: LocalizedText) {
    PARTY("confetti", LocalizedText("Bulis", "Party")),
    TALK("chat-circle-dots", LocalizedText("Beszélgetős", "Talk")),
    FUNNY("smiley", LocalizedText("Vicces", "Funny")),
    FLIP("arrows-clockwise", LocalizedText("Fordulatos", "Surprise")),
    THRILL("fire", LocalizedText("Izgi", "Tense")),
}

/** An optional extra rule the players keep themselves; it never changes how the game is scored by the app. */
data class Twist(val key: String, val kind: TwistKind, val name: LocalizedText, val text: LocalizedText)

internal fun party(key: String, hu: String, huText: String, en: String, enText: String) =
    twist(key, TwistKind.PARTY, hu, huText, en, enText)

internal fun talk(key: String, hu: String, huText: String, en: String, enText: String) =
    twist(key, TwistKind.TALK, hu, huText, en, enText)

internal fun funny(key: String, hu: String, huText: String, en: String, enText: String) =
    twist(key, TwistKind.FUNNY, hu, huText, en, enText)

internal fun flip(key: String, hu: String, huText: String, en: String, enText: String) =
    twist(key, TwistKind.FLIP, hu, huText, en, enText)

internal fun thrill(key: String, hu: String, huText: String, en: String, enText: String) =
    twist(key, TwistKind.THRILL, hu, huText, en, enText)

private fun twist(key: String, kind: TwistKind, hu: String, huText: String, en: String, enText: String) =
    Twist(key, kind, LocalizedText(hu, en), LocalizedText(huText, enText))
