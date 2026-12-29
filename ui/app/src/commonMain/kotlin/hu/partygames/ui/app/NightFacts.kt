package hu.partygames.ui.app

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.NightRecord
import hu.partygames.core.model.standings

/** A sip is about three centilitres, a mug half a litre. */
private const val SIPS_PER_MUG = 17
private const val SHOWN = 8

/** One curiosity: whom or what it is about in [big], and the story of it. */
internal data class NightFact(val icon: String, val title: LocalizedText, val big: String, val text: LocalizedText)

private typealias Fact = LocalizedText

internal typealias Night = Map<String, NightRecord>

/** The one and only name with the most of [value], if there is one and it is worth telling. */
private fun Night.sole(least: Int = 1, value: (NightRecord) -> Int): Pair<String, Int>? {
    val top = values.maxOfOrNull(value) ?: return null
    val names = filterValues { value(it) == top }.keys
    return names.singleOrNull()?.takeIf { top >= least }?.let { it to top }
}

private fun magnet(night: Night): NightFact? {
    val all = night.values.sumOf { it.sips }
    val (name, sips) = night.sole(3) { it.sips } ?: return null
    val share = sips * 100 / all
    return NightFact(
        "beer-stein",
        LocalizedText("A korsó mágnese", "Mug magnet"),
        name,
        Fact(
            "Az összes korty $share%-a nála kötött ki.",
            "$share% of all sips ended up there.",
        ),
    )
}

private fun alone(night: Night): NightFact? {
    val drinkers = night.entries.sortedByDescending { it.value.sips }
    if (drinkers.size < 3) return null
    val (first, second, third) = drinkers
    val both = second.value.sips + third.value.sips
    return NightFact(
        "beer-stein",
        LocalizedText("Egyszemélyes hadsereg", "One-man army"),
        first.key,
        Fact(
            "Egyedül annyit ivott, mint ${second.key} és ${third.key} együtt.",
            "Drank as much alone as ${second.key} and ${third.key} together.",
        ),
    ).takeIf { both > 0 && first.value.sips >= both }
}

private fun price(night: Night): NightFact? {
    val dearest = night.entries.filter { it.value.points > 0 && it.value.sips > it.value.points }
        .maxByOrNull { it.value.sips * 100 / it.value.points } ?: return null
    val each = (dearest.value.sips + dearest.value.points / 2) / dearest.value.points
    return NightFact(
        "mask-happy",
        LocalizedText("Drága hobbi", "Expensive hobby"),
        dearest.key,
        Fact(
            "Minden pontért átlag $each kortyot fizetett.",
            "Paid about $each sips for every point.",
        ),
    )
}

private fun winless(night: Night): NightFact? {
    val (name, games) = night.filterValues { it.wins == 0 }.sole(2) { it.games } ?: return null
    return NightFact(
        "clover",
        LocalizedText("Erkölcsi győztes", "Moral winner"),
        name,
        Fact(
            "$games játékból egyet sem nyert. Papíron is bejegyezve.",
            "Won none of $games games. It is official.",
        ),
    )
}

private fun last(night: Night): NightFact? {
    val (name, times) = night.sole(2) { it.lasts } ?: return null
    return NightFact(
        "clover",
        LocalizedText("Sereghajtó", "Bringing up the rear"),
        name,
        Fact(
            "$times-szor zárta a sort. Valakinek ezt is vállalnia kell.",
            "Came last $times times. Somebody has to.",
        ),
    )
}

private fun blank(night: Night): NightFact? {
    val (name, times) = night.sole(2) { it.blanks } ?: return null
    return NightFact(
        "mask-happy",
        LocalizedText("Láthatatlan köpeny", "Invisibility cloak"),
        name,
        Fact(
            "$times játékban egy pontot sem szerzett. Ott volt egyáltalán?",
            "Scored nothing in $times games. Were they even there?",
        ),
    )
}

private fun burst(night: Night): NightFact? {
    val (name, best) = night.sole(3) { it.best } ?: return null
    return NightFact(
        "star",
        LocalizedText("Elszabadult", "On fire"),
        name,
        Fact(
            "Egyetlen játékban $best pontot vitt el.",
            "Took $best points in a single game.",
        ),
    )
}

private fun gap(night: Night): NightFact? {
    val top = night.values.map { it.points }.sortedDescending()
    if (top.size < 2 || top[0] == 0) return null
    val (first, second) = night.standings().map { it.first }
    val difference = top[0] - top[1]
    return when {
        difference == 0 -> NightFact(
            "trophy",
            LocalizedText("Az élbolyban", "At the top"),
            first,
            Fact(
                "$first és $second holtversenyben áll. Ez visszavágóért kiált.",
                "$first and $second are tied. This calls for a rematch.",
            ),
        )

        difference <= 2 -> NightFact(
            "trophy",
            LocalizedText("Az élbolyban", "At the top"),
            first,
            Fact(
                "Hajszálon múlik: $second csak $difference ponttal jár $first mögött.",
                "Neck and neck: $second is only $difference behind $first.",
            ),
        )

        difference >= top[1] && top[1] > 0 -> NightFact(
            "trophy",
            LocalizedText("Az élbolyban", "At the top"),
            first,
            Fact(
                "$first messze elhúzott: legalább kétszer annyi pontja van, mint bárki másnak.",
                "$first is out of sight, with at least twice anyone else's points.",
            ),
        )

        else -> null
    }
}

private fun tank(night: Night): NightFact? {
    val sips = night.values.sumOf { it.sips }
    if (sips < SIPS_PER_MUG) return null
    val mugs = sips / SIPS_PER_MUG
    return NightFact(
        "beer-stein",
        LocalizedText("A társaság tankja", "The table's tank"),
        "$sips",
        Fact(
            "A társaság eddig $sips kortyot ivott, ez nagyjából $mugs korsó. Igyatok vizet is!",
            "The table has had $sips sips, about $mugs mugs. Have some water too!",
        ),
    )
}

/** The odd and funny things the evening's numbers say; only those that are true and stand out. */
internal fun nightFacts(night: Night, names: (String) -> String? = { null }): List<NightFact> = listOfNotNull(
    comeback(night),
    lastRound(night),
    dethroned(night),
    twins(night),
    thirstyGame(night, names),
    gap(night),
    again(night, names),
    hot(night),
    edges(night),
    clock(night),
    tower(night),
    taste(night, names),
    frozen(night),
    clockwork(night),
    magnet(night),
    alone(night),
    price(night),
    last(night),
    blank(night),
    winless(night),
    burst(night),
    tank(night),
).filter { it.big.isNotEmpty() }.take(SHOWN)
