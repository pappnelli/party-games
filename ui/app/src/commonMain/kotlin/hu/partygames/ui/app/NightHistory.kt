package hu.partygames.ui.app

import hu.partygames.core.content.LocalizedText

/** The games of the evening this far back count as "lately". */
private const val LATELY = 3

/** Points after the first [games] games, for those who sat there from the start. */
private fun Night.after(games: Int): Map<String, Int> = mapValues { it.value.history.take(games).sum() }

private fun Night.wholeEvening(least: Int): Int? =
    values.map { it.history.size }.distinct().singleOrNull()?.takeIf { it >= least && size > 1 }

private fun Map<String, Int>.first(): String? {
    val top = values.maxOrNull() ?: return null
    return filterValues { it == top }.keys.singleOrNull()
}

/** Whoever leads now was at the very back half way through. */
internal fun comeback(night: Night): NightFact? {
    val games = night.wholeEvening(4) ?: return null
    val half = night.after(games / 2)
    val bottom = half.values.min()
    val leader = night.after(games).first()?.takeIf { half[it] == bottom && half.values.any { p -> p > bottom } }
    return leader?.let {
        NightFact(
            "star",
            LocalizedText("Nagy visszatérés", "The great comeback"),
            it,
            LocalizedText(
                "Félidőben még leghátul kullogott, most mindenki a hátát nézi.",
                "Dead last at half time, and now everyone is looking at their back.",
            ),
        )
    }
}

/** Who was ahead after the most games, if that is not who is ahead now. */
internal fun dethroned(night: Night): NightFact? {
    val games = night.wholeEvening(4) ?: return null
    val longest = (1..games).mapNotNull { night.after(it).first() }.groupingBy { it }.eachCount()
        .maxByOrNull { it.value }
    val now = night.after(games).first()
    val lost = longest?.takeIf { now != null && it.key != now && it.value > 1 }
    return lost?.let {
        NightFact(
            "trophy",
            LocalizedText("Elveszített trón", "The lost throne"),
            it.key,
            LocalizedText(
                "${it.value} játék után is vezetett, aztán jött $now.",
                "Led after ${it.value} of the games, then along came $now.",
            ),
        )
    }
}

/** The most points in the last few games. */
internal fun hot(night: Night): NightFact? {
    val lately = night.filterValues { it.history.size > LATELY }
        .mapValues { it.value.history.takeLast(LATELY).sum() }
    val name = lately.first()?.takeIf { lately.getValue(it) > 0 } ?: return null
    val points = lately.getValue(name)
    return NightFact(
        "star",
        LocalizedText("Most forró", "On a hot streak"),
        name,
        LocalizedText(
            "Az utolsó $LATELY játékban $points pont. Vele most ne kezdjetek ki.",
            "$points points in the last $LATELY games. Do not cross them now.",
        ),
    )
}

/** Nothing for a while, after having scored before. */
internal fun frozen(night: Night): NightFact? {
    val silent = night.filterValues { record ->
        record.points > 0 && record.history.size > LATELY && record.history.takeLast(LATELY).all { it == 0 }
    }.keys.singleOrNull() ?: return null
    return NightFact(
        "lightbulb",
        LocalizedText("Befagyott", "Frozen"),
        silent,
        LocalizedText(
            "$LATELY játék óta egy árva pont sem. Valaki hozzon neki egy takarót.",
            "Not one point in $LATELY games. Somebody bring a blanket.",
        ),
    )
}

/** Scored in every single game. */
internal fun clockwork(night: Night): NightFact? {
    val steady = night.filterValues { record ->
        record.history.size > LATELY && record.history.all { it > 0 }
    }.keys.singleOrNull() ?: return null
    return NightFact(
        "clover",
        LocalizedText("Svájci óra", "Like clockwork"),
        steady,
        LocalizedText(
            "Minden játékban szerzett pontot. Gyanúsan megbízható.",
            "Scored in every single game. Suspiciously reliable.",
        ),
    )
}

/** The one who keeps winning one game, or wins all sorts. */
internal fun taste(night: Night, names: (String) -> String?): NightFact? {
    val (player, record) = night.entries.filter { it.value.won.size > 1 }.maxByOrNull { it.value.won.size }
        ?.toPair() ?: return null
    val kinds = record.won.distinct()
    val only = kinds.singleOrNull()?.let(names)
    return when {
        only != null -> NightFact(
            "dice-five",
            LocalizedText("Egyetlen fegyver", "One trick"),
            player,
            LocalizedText(
                "Minden győzelme ugyanaz: $only. Kérjetek visszavágót másban!",
                "Every win is $only. Ask for a rematch in something else!",
            ),
        )

        kinds.size > 2 -> NightFact(
            "dice-five",
            LocalizedText("Mindenevő", "All-rounder"),
            player,
            LocalizedText(
                "${kinds.size} különböző játékban is nyert. Nincs hova bújni.",
                "Has won ${kinds.size} different games. There is nowhere to hide.",
            ),
        )

        else -> null
    }
}
