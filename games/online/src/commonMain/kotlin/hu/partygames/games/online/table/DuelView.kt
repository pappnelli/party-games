@file:Suppress("MatchingDeclarationName")

package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.PlayerId

private const val WEAPON_TINT = 4
private const val GEAR_TINT = 3
private const val STRIKE_TINT = 1

/** What the table, or [viewer] alone, sees of a duel. */
internal fun duelView(base: TableView, data: DuelData, step: String, viewer: PlayerId?, asked: Boolean): TableView {
    val own = viewer?.let { data.of(it) }
    return base.copy(
        title = title(data, step),
        info = data.log.takeIf { it.isNotEmpty() }?.let { lines ->
            text(lines.joinToString("\n") { it.hu }, lines.joinToString("\n") { it.en })
        },
        board = data.order.map { line(data, it, step) },
        secret = listOfNotNull(own?.let(::secret)),
        help = own?.let(::help).orEmpty(),
        hand = viewer?.let { player ->
            data.of(player).hand.mapIndexed { index, card ->
                face(card, "c$index".takeIf { asked && data.playable(step, player, card) })
            }
        }.orEmpty(),
        task = task(data, step),
    )
}

private fun title(data: DuelData, step: String): LocalizedText {
    val name = data.name(data.current)
    val aimed = data.play?.targets.orEmpty()
    return when (step) {
        "over" -> winnerTitle(data)

        "target" -> {
            val kind = data.play!!.card.kind.label
            text("$name: kire? (${kind.hu})", "$name: at whom? (${kind.en})")
        }

        "parry" -> text("${data.name(aimed.single())}, háríts!", "${data.name(aimed.single())}, parry!")

        "brawl" -> text("Tömegverekedés: mindenki hárítson!", "Brawl: everyone parry!")

        "duel" -> text("Kihívás: ${data.name(data.duellist!!)} jön", "Challenge: ${data.name(data.duellist)} answers")

        "discard" -> text("$name: túl sok a lap", "$name: too many cards")

        else -> text("$name jön", "$name's turn")
    }
}

private fun winnerTitle(data: DuelData): LocalizedText = when (data.fighters.winners().first()) {
    DuelRole.OUTLAW -> text("A betyárok nyertek!", "The outlaws win!")
    DuelRole.LONER -> text("A magányos farkas nyert!", "The lone wolf wins!")
    else -> text("A kapitány és a testőrei nyertek!", "The captain and the guards win!")
}

/** A player as the whole table knows them; a side is shown for the captain, the fallen and at the end. */
private fun line(data: DuelData, player: PlayerId, step: String): Line {
    val fighter = data.of(player)
    val known = step == "over" || !fighter.alive || fighter.role == DuelRole.CAPTAIN
    fun head(life: String, cards: String, out: String): String {
        val state = if (fighter.alive) "${fighter.life} $life · ${fighter.hand.size} $cards" else out
        return "${data.name(player)}  $state"
    }
    fun details(hero: String, role: String, gear: String) =
        listOfNotNull(hero, role.takeIf { known }, gear.ifEmpty { null }).joinToString(" · ")
    return Line(
        text(head("élet", "lap", "kiesett"), head("life", "cards", "out")),
        listOf(
            text(
                details(fighter.hero.label.hu, fighter.role.label.hu, fighter.gear.joinToString { it.kind.label.hu }),
                details(fighter.hero.label.en, fighter.role.label.en, fighter.gear.joinToString { it.kind.label.en }),
            ),
        ),
        strong = player == data.current && step != "over",
    )
}

private fun secret(fighter: Fighter): LocalizedText = text(
    "Titkod: ${fighter.role.label.hu}. ${fighter.role.goal.hu}\n" +
        "${fighter.hero.label.hu}: ${fighter.hero.gift.hu}",
    "Your side: ${fighter.role.label.en}. ${fighter.role.goal.en}\n" +
        "${fighter.hero.label.en}: ${fighter.hero.gift.en}",
)

/** What the cards in hand and on the table in front do, once each. */
private fun help(fighter: Fighter): List<LocalizedText> = (fighter.hand + fighter.gear).map { it.kind }.distinct()
    .map { text("${it.label.hu}: ${it.help.hu}", "${it.label.en}: ${it.help.en}") }

private fun face(card: DuelCard, move: String?): Face {
    val tint = when {
        card.kind == DuelKind.STRIKE -> STRIKE_TINT
        card.kind.reach > 0 -> WEAPON_TINT
        card.kind.gear -> GEAR_TINT
        else -> 0
    }
    return Face(card.kind.label, tint, move)
}

private fun task(data: DuelData, step: String): Task? = when (step) {
    "over" -> null
    "target" -> targetPick(data)
    else -> Task.Play(listOfNotNull(button(step)))
}

private fun button(step: String): LocalizedText? = when (step) {
    "turn" -> text("Kör vége", "End turn")
    "parry", "brawl" -> text("Nem hárítok (−1 élet)", "I take the hit (−1 life)")
    "duel" -> text("Feladom (−1 élet)", "I give up (−1 life)")
    else -> null
}

private fun targetPick(data: DuelData): Task =
    Task.Pick(data.targets().map { same(data.name(it)) } + text("Mégse", "Cancel"))
