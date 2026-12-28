package hu.partygames.ui.app

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.NightRecord
import hu.partygames.core.model.standings

/** A sip is about three centilitres, a mug half a litre. */
private const val SIPS_PER_MUG = 17
private const val SHOWN = 7

private typealias Fact = LocalizedText

private typealias Night = Map<String, NightRecord>

/** The one and only name with the most of [value], if there is one and it is worth telling. */
private fun Night.sole(least: Int = 1, value: (NightRecord) -> Int): Pair<String, Int>? {
    val top = values.maxOfOrNull(value) ?: return null
    val names = filterValues { value(it) == top }.keys
    return names.singleOrNull()?.takeIf { top >= least }?.let { it to top }
}

private fun magnet(night: Night): LocalizedText? {
    val all = night.values.sumOf { it.sips }
    val (name, sips) = night.sole(3) { it.sips } ?: return null
    val share = sips * 100 / all
    return Fact(
        "A korsó mágnese: $name. Az összes korty $share%-a nála kötött ki.",
        "Mug magnet: $name. $share% of all sips ended up there.",
    )
}

private fun alone(night: Night): LocalizedText? {
    val drinkers = night.entries.sortedByDescending { it.value.sips }
    if (drinkers.size < 3) return null
    val (first, second, third) = drinkers
    val both = second.value.sips + third.value.sips
    return Fact(
        "${first.key} egyedül annyit ivott, mint ${second.key} és ${third.key} együtt.",
        "${first.key} drank as much alone as ${second.key} and ${third.key} together.",
    ).takeIf { both > 0 && first.value.sips >= both }
}

private fun price(night: Night): LocalizedText? {
    val dearest = night.entries.filter { it.value.points > 0 && it.value.sips > it.value.points }
        .maxByOrNull { it.value.sips * 100 / it.value.points } ?: return null
    val each = (dearest.value.sips + dearest.value.points / 2) / dearest.value.points
    return Fact(
        "${dearest.key} minden pontért átlag $each kortyot fizetett. Drága hobbi.",
        "${dearest.key} paid about $each sips for every point. An expensive hobby.",
    )
}

private fun winless(night: Night): LocalizedText? {
    val (name, games) = night.filterValues { it.wins == 0 }.sole(2) { it.games } ?: return null
    return Fact(
        "$name $games játékból egyet sem nyert. Erkölcsi győztes, papíron is bejegyezve.",
        "$name won none of $games games. The moral winner, officially.",
    )
}

private fun last(night: Night): LocalizedText? {
    val (name, times) = night.sole(2) { it.lasts } ?: return null
    return Fact(
        "$name $times-szor zárta a sort. Valakinek ezt is vállalnia kell.",
        "$name came last $times times. Somebody has to.",
    )
}

private fun blank(night: Night): LocalizedText? {
    val (name, times) = night.sole(2) { it.blanks } ?: return null
    return Fact(
        "Láthatatlan köpeny díj: $name $times játékban egy pontot sem szerzett.",
        "Invisibility cloak: $name scored nothing in $times games.",
    )
}

private fun burst(night: Night): LocalizedText? {
    val (name, best) = night.sole(3) { it.best } ?: return null
    return Fact(
        "Egyszer elszabadult: $name egyetlen játékban $best pontot vitt el.",
        "On fire once: $name took $best points in a single game.",
    )
}

private fun gap(night: Night): LocalizedText? {
    val top = night.values.map { it.points }.sortedDescending()
    if (top.size < 2 || top[0] == 0) return null
    val (first, second) = night.standings().map { it.first }
    val difference = top[0] - top[1]
    return when {
        difference == 0 -> Fact(
            "$first és $second holtversenyben áll. Ez visszavágóért kiált.",
            "$first and $second are tied. This calls for a rematch.",
        )

        difference <= 2 -> Fact(
            "Hajszálon múlik: $second csak $difference ponttal jár $first mögött.",
            "Neck and neck: $second is only $difference behind $first.",
        )

        difference >= top[1] && top[1] > 0 -> Fact(
            "$first messze elhúzott: több mint kétszer annyi pontja van, mint bárki másnak.",
            "$first is out of sight, with at least twice anyone else's points.",
        )

        else -> null
    }
}

private fun tank(night: Night): LocalizedText? {
    val sips = night.values.sumOf { it.sips }
    if (sips < SIPS_PER_MUG) return null
    val mugs = sips / SIPS_PER_MUG
    return Fact(
        "A társaság eddig $sips kortyot ivott, ez nagyjából $mugs korsó. Igyatok vizet is!",
        "The table has had $sips sips, about $mugs mugs. Have some water too!",
    )
}

/** The odd and funny things the evening's numbers say; only those that are true and stand out. */
internal fun nightFacts(night: Night): List<LocalizedText> = listOfNotNull(
    gap(night),
    magnet(night),
    alone(night),
    price(night),
    last(night),
    blank(night),
    winless(night),
    burst(night),
    tank(night),
).take(SHOWN)
