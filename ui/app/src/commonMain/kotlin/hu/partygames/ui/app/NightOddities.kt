package hu.partygames.ui.app

import hu.partygames.core.content.LocalizedText

private const val EGG_MINUTES = 6
private const val CAN_CM = 12
private const val GIRAFFE_CM = 500

/** What every game of the evening is measured by: whoever was there for the most of them. */
private fun Night.games(): List<String> = values.maxByOrNull { it.played.size }?.played.orEmpty()

/** The game that cost the most sips. */
internal fun thirstyGame(night: Night, names: (String) -> String?): NightFact? {
    val sips = mutableMapOf<String, Int>()
    night.values.forEach { record ->
        record.played.zip(record.drinks).forEach { (game, drunk) -> sips[game] = (sips[game] ?: 0) + drunk }
    }
    val (game, drunk) = sips.maxByOrNull { it.value }?.toPair()?.takeIf { sips.size > 1 && it.second > 3 }
        ?: return null
    return NightFact(
        "beer-stein",
        LocalizedText("A legszomjasabb játék", "The thirstiest game"),
        names(game).orEmpty(),
        LocalizedText(
            "$drunk korty fogyott alatta. Ez már nem játék, ez vendéglátás.",
            "It cost $drunk sips. That is not a game, that is catering.",
        ),
    )
}

/** A game that was asked for again and again. */
internal fun again(night: Night, names: (String) -> String?): NightFact? {
    val (game, times) = night.games().groupingBy { it }.eachCount().maxByOrNull { it.value }
        ?.toPair()?.takeIf { it.second > 1 } ?: return null
    return NightFact(
        "dice-five",
        LocalizedText("A buli slágere", "Hit of the party"),
        names(game).orEmpty(),
        LocalizedText("$times-szer ment le. Ez már kapcsolat.", "Played $times times. This is a relationship now."),
    )
}

/** Two people who drank exactly the same. */
internal fun twins(night: Night): NightFact? {
    val (sips, pair) = night.entries.groupBy { it.value.sips }.entries
        .filter { it.key > 1 && it.value.size == 2 }.maxByOrNull { it.key }?.toPair() ?: return null
    val (one, other) = pair.map { it.key }
    return NightFact(
        "clover",
        LocalizedText("Ikerlelkek", "Twin souls"),
        "$one + $other",
        LocalizedText(
            "Hajszálra ugyanannyit ittak: $sips kortyot. Összebeszéltek?",
            "Exactly $sips sips each. Did they plan this?",
        ),
    )
}

/** The most and the fewest sips at one table. */
internal fun edges(night: Night): NightFact? {
    if (night.size < 2) return null
    val most = night.maxBy { it.value.sips }
    val least = night.minBy { it.value.sips }
    return NightFact(
        "mask-happy",
        LocalizedText("Az asztal két vége", "Both ends of the table"),
        "${most.value.sips} : ${least.value.sips}",
        LocalizedText(
            "${most.key} és ${least.key} kortyai. Egy asztal, két külön buli.",
            "The sips of ${most.key} and ${least.key}. One table, two different parties.",
        ),
    ).takeIf { most.value.sips - least.value.sips > 4 }
}

/** Drank little in the first half and a lot in the second. */
internal fun lastRound(night: Night): NightFact? {
    val (name, second) = night.filterValues { it.drinks.size > 3 }
        .mapValues { (_, it) -> it.drinks.take(it.drinks.size / 2).sum() to it.drinks.drop(it.drinks.size / 2).sum() }
        .filterValues { (first, second) -> second > 3 && second >= first * 3 }
        .maxByOrNull { it.value.second }?.toPair() ?: return null
    return NightFact(
        "beer-stein",
        LocalizedText("Későn érő típus", "Late bloomer"),
        name,
        LocalizedText(
            "A buli első felében ${second.first} korty, a másodikban ${second.second}. Valami elszakadt.",
            "${second.first} sips in the first half, ${second.second} in the second. Something snapped.",
        ),
    )
}

/** The usual length of the games played, in soft-boiled eggs. */
internal fun clock(night: Night): NightFact? {
    val minutes = night.games().sumOf { Minutes[it] ?: 0 }.takeIf { it >= 4 * EGG_MINUTES } ?: return null
    return NightFact(
        "lightbulb",
        LocalizedText("Lágytojásban mérve", "Measured in soft-boiled eggs"),
        "${minutes / EGG_MINUTES}",
        LocalizedText(
            "Nagyjából $minutes percet játszottatok. Ennyi lágy tojás készült volna el egymás után.",
            "You played for about $minutes minutes. That many eggs could have been boiled in a row.",
        ),
    )
}

/** All the points on top of each other, as beer cans. */
internal fun tower(night: Night): NightFact? {
    val height = night.values.sumOf { it.points } * CAN_CM
    if (height < 2 * CAN_CM * CAN_CM) return null
    val metres = "${height / 100},${height / 10 % 10}"
    val giraffe = height >= GIRAFFE_CM
    return NightFact(
        "star",
        LocalizedText("Ponttorony", "Tower of points"),
        "$metres m",
        LocalizedText(
            "Ilyen magas lenne, ha minden pont egy sörösdoboz volna. " +
                if (giraffe) "Egy zsiráf már felnézne rá." else "Zsiráfhoz még kevés, játsszatok tovább!",
            "How tall it would be if every point were a beer can. " +
                if (giraffe) "A giraffe would look up to it." else "Still short of a giraffe, play on!",
        ),
    )
}
