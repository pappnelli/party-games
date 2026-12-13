package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.PlayerId

/** Who is on whose side. Only the captain is known from the start. */
enum class DuelRole(val label: LocalizedText, val goal: LocalizedText) {
    CAPTAIN(
        text("Kapitány", "Captain"),
        text("Ejtsétek ki az összes betyárt és a magányos farkast.", "Take out every outlaw and the lone wolf."),
    ),
    GUARD(
        text("Testőr", "Guard"),
        text("Védd meg a kapitányt; vele együtt nyersz.", "Keep the captain standing; you win together."),
    ),
    OUTLAW(
        text("Betyár", "Outlaw"),
        text("Ejtsétek ki a kapitányt.", "Take out the captain."),
    ),
    LONER(
        text("Magányos farkas", "Lone wolf"),
        text("Maradj utolsónak: a kapitány essen ki utoljára.", "Be the last one left, the captain falling last."),
    ),
}

/** A character everyone can see; each bends one rule. */
enum class DuelHero(val label: LocalizedText, val gift: LocalizedText) {
    STRONG(text("Vasgyúró", "Iron Arm"), text("Eggyel több élet.", "One life more.")),
    QUICK(text("Fürge Kezű", "Quick Fingers"), text("Kettő helyett három lapot húz.", "Draws three cards, not two.")),
    HAWK(text("Sasszem", "Hawkeye"), text("Eggyel messzebbre ér el.", "Reaches one seat farther.")),
    SHADOW(text("Árnyék", "Shadow"), text("Eggyel nehezebb elérni.", "Is one seat harder to reach.")),
    PACKRAT(text("Gyűjtögető", "Pack Rat"), text("Két lappal többet tarthat.", "May keep two cards more.")),
    HOTHEAD(text("Forrófejű", "Hothead"), text("Körönként bármennyit csaphat.", "Any number of strikes a turn.")),
    TOUGH(text("Szívós", "Tough Nut"), text("Ha sebet kap, lapot húz.", "Draws a card when hurt.")),
    MEDIC(text("Felcser", "Field Medic"), text("A fröccs kettőt gyógyít rajta.", "A drink heals two.")),
}

/** @param reach how far a weapon reaches; zero for everything that is not one. */
enum class DuelKind(
    val label: LocalizedText,
    val help: LocalizedText,
    val copies: Int,
    val reach: Int = 0,
    val gear: Boolean = false,
) {
    STRIKE(
        text("⚔️ Csapás", "⚔️ Strike"),
        text(
            "Elérhető játékosra: hárít, vagy elveszít egy életet. Körönként egy.",
            "At a player in reach: they parry or lose a life. One a turn.",
        ),
        22,
    ),
    PARRY(
        text("🛡️ Hárítás", "🛡️ Parry"),
        text("Kivéd egy csapást vagy a tömegverekedést.", "Stops a strike or a brawl."),
        14,
    ),
    DRINK(
        text("🍷 Fröccs", "🍷 Drink"),
        text("Visszaad egy életet.", "Gives one life back."),
        7,
    ),
    CHALLENGE(
        text("🤺 Kihívás", "🤺 Challenge"),
        text(
            "Bárkire: felváltva csaptok; akinek elfogy, sebet kap.",
            "At anyone: you strike in turns; who runs out is hurt.",
        ),
        3,
    ),
    BRAWL(
        text("💥 Tömegverekedés", "💥 Brawl"),
        text("Mindenki más hárít, vagy elveszít egy életet.", "Everyone else parries or loses a life."),
        2,
    ),
    PICKPOCKET(
        text("🫳 Zsebmetszés", "🫳 Pickpocket"),
        text("A szomszédodtól elveszel egy lapot.", "Take a card from a neighbour."),
        4,
    ),
    DISARM(
        text("🪓 Lefegyverzés", "🪓 Disarm"),
        text("Bárkitől eldobatsz egy lapot.", "Make anyone throw a card away."),
        4,
    ),
    SUPPLIES(
        text("📦 Utánpótlás", "📦 Supplies"),
        text("Húzol két lapot.", "Draw two cards."),
        3,
    ),
    TOAST(
        text("🥂 Koccintás", "🥂 Toast"),
        text("Mindenki visszakap egy életet.", "Everyone gets one life back."),
        1,
    ),
    STICK(
        text("🏑 Hosszú bot (2)", "🏑 Long stick (2)"),
        text("Fegyver: két székre elér.", "Weapon: reaches two seats."),
        3,
        reach = 2,
        gear = true,
    ),
    SLING(
        text("🪃 Parittya (3)", "🪃 Sling (3)"),
        text("Fegyver: három székre elér.", "Weapon: reaches three seats."),
        2,
        reach = 3,
        gear = true,
    ),
    BOW(
        text("🏹 Íj (4)", "🏹 Bow (4)"),
        text("Fegyver: négy székre elér.", "Weapon: reaches four seats."),
        1,
        reach = 4,
        gear = true,
    ),
    SHIELD(
        text("🪵 Pajzs", "🪵 Shield"),
        text("Előtted marad: a csapást néha magától kivédi.", "Stays with you: sometimes stops a strike by itself."),
        2,
        gear = true,
    ),
    BOOTS(
        text("🥾 Futócipő", "🥾 Running shoes"),
        text("Előtted marad: eggyel nehezebb elérni.", "Stays with you: one seat harder to reach."),
        2,
        gear = true,
    ),
    SPYGLASS(
        text("🔭 Messzelátó", "🔭 Spyglass"),
        text("Előtted marad: eggyel messzebbre érsz.", "Stays with you: you reach one seat farther."),
        1,
        gear = true,
    ),
}

data class DuelCard(val id: Int, val kind: DuelKind)

data class Fighter(
    val role: DuelRole,
    val hero: DuelHero,
    val life: Int,
    val hand: List<DuelCard> = emptyList(),
    val gear: List<DuelCard> = emptyList(),
) {
    val alive get() = life > 0

    val maxLife get() = BASE_LIFE + (if (hero == DuelHero.STRONG) 1 else 0) + (if (role == DuelRole.CAPTAIN) 1 else 0)

    /** Cards that may be kept at the end of a turn. */
    val limit get() = life + if (hero == DuelHero.PACKRAT) 2 else 0

    fun has(kind: DuelKind) = gear.any { it.kind == kind }

    val reach get() = maxOf(1, gear.maxOfOrNull { it.kind.reach } ?: 1)
}

private const val BASE_LIFE = 4

/** The roles for 4 to 8 players. */
internal fun duelRoles(players: Int): List<DuelRole> {
    val outlaws = when (players) {
        4, 5 -> 2
        6, 7 -> 3
        else -> 4
    }
    val guards = players - outlaws - 2
    return listOf(DuelRole.CAPTAIN, DuelRole.LONER) + List(outlaws) { DuelRole.OUTLAW } +
        List(guards) { DuelRole.GUARD }
}

internal fun duelDeck(): List<DuelCard> =
    DuelKind.entries.flatMap { kind -> List(kind.copies) { kind } }.mapIndexed { id, kind -> DuelCard(id, kind) }

/**
 * Whether [from] can strike [to]. Seats are counted the shorter way round among those still standing;
 * shoes and the shadow push a target away, the spyglass and the hawk pull it closer.
 */
internal fun Map<PlayerId, Fighter>.reaches(order: List<PlayerId>, from: PlayerId, to: PlayerId): Boolean =
    distance(order, from, to) <= getValue(from).reach

internal fun Map<PlayerId, Fighter>.distance(order: List<PlayerId>, from: PlayerId, to: PlayerId): Int {
    val seats = order.filter { getValue(it).alive }
    val apart = (seats.indexOf(to) - seats.indexOf(from)).mod(seats.size)
    val target = getValue(to)
    val shooter = getValue(from)
    var far = minOf(apart, seats.size - apart)
    if (target.hero == DuelHero.SHADOW) far++
    if (target.has(DuelKind.BOOTS)) far++
    if (shooter.hero == DuelHero.HAWK) far--
    if (shooter.has(DuelKind.SPYGLASS)) far--
    return maxOf(1, far)
}

/** Who has won, if anybody yet. */
internal fun Map<PlayerId, Fighter>.winners(): Set<DuelRole> = winnersAmong(values.filter { it.alive }.map { it.role })

/** Which sides have won when only [standing] are still in the fight. */
internal fun winnersAmong(standing: List<DuelRole>): Set<DuelRole> = when {
    DuelRole.CAPTAIN !in standing ->
        if (standing == listOf(DuelRole.LONER)) setOf(DuelRole.LONER) else setOf(DuelRole.OUTLAW)

    DuelRole.OUTLAW !in standing && DuelRole.LONER !in standing -> setOf(DuelRole.CAPTAIN, DuelRole.GUARD)

    else -> emptySet()
}
