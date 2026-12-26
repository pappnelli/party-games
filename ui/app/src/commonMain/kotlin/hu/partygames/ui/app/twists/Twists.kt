package hu.partygames.ui.app.twists

/** The twists of every game, by game id. A game plays the same on one phone and in a room. */
object Twists {
    private val byGame: Map<String, List<Twist>> by lazy {
        QuestionTwists + QuickTwists + RoleTwists + WritingTwists + DrawingTwists + CardTwists + PartyTwists
    }

    /** Ids under which a game appears elsewhere, mapped to the id its twists are written for. */
    private val aliases = mapOf(
        "emoji-puzzle" to "emoji",
        "thirty-one" to "thirty-one-table",
        "makao" to "makao-table",
        "president" to "president-table",
    )

    fun of(game: String): List<Twist> = byGame[aliases[game] ?: game].orEmpty()
}
