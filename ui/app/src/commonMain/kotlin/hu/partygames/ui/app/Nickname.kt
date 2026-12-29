package hu.partygames.ui.app

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.model.NightRecord
import hu.partygames.core.model.standings

/** What somebody was tonight, and the numbers that say so. */
internal class Nickname(val title: LocalizedText, val why: LocalizedText)

private class Rule(val fits: Night.(NightRecord) -> Boolean, val name: (NightRecord) -> Nickname)

private fun Night.top(value: (NightRecord) -> Int) = values.maxOf(value)

/** The most telling first. Each is given to one person only. */
private val Rules = listOf(
    Rule({ it.lasts > 1 && it.lasts == top { r -> r.lasts } }) {
        Nickname(
            LocalizedText("A hátvéd", "The rearguard"),
            LocalizedText(
                "${it.lasts} utolsó hely. Valakinek hátulról is figyelni kell.",
                "${it.lasts} last places. Somebody has to watch the back.",
            ),
        )
    },
    Rule({ it.sips > 2 && it.sips == top { r -> r.sips } }) {
        Nickname(
            LocalizedText("A szivacs", "The sponge"),
            LocalizedText(
                "${it.sips} korty. A pohara kérvényezte a szabadságát.",
                "${it.sips} sips. The glass has asked for a day off.",
            ),
        )
    },
    Rule({ it.bestStreak > 1 && it.bestStreak == top { r -> r.bestStreak } }) {
        Nickname(
            LocalizedText("A gőzhenger", "The steamroller"),
            LocalizedText(
                "${it.bestStreak} győzelem zsinórban. Fékezni nem tud.",
                "${it.bestStreak} wins in a row. No brakes fitted.",
            ),
        )
    },
    Rule({ it.points > 2 && it.points == top { r -> r.points } }) {
        Nickname(
            LocalizedText("A pontporszívó", "The point vacuum"),
            LocalizedText(
                "${it.points} pontot szippantott fel. Másnak alig maradt.",
                "Sucked up ${it.points} points and left hardly any.",
            ),
        )
    },
    Rule({ it.points > 0 && it.sips == 0 && top { r -> r.sips } > 0 }) {
        Nickname(
            LocalizedText("A józan ész", "The voice of reason"),
            LocalizedText(
                "${it.points} pont, nulla korty. Gyanús.",
                "Points: ${it.points}, sips: 0. Suspicious.",
            ),
        )
    },
    Rule({ it.points > 0 && it.sips == it.points }) {
        Nickname(
            LocalizedText("A könyvelő", "The accountant"),
            LocalizedText(
                "${it.points} pont, ${it.sips} korty. A mérleg fillérre kijött.",
                "Points ${it.points}, sips ${it.sips}. The books balance.",
            ),
        )
    },
    Rule({ it.points == 0 && it.sips > 1 && top { r -> r.points } > 0 }) {
        Nickname(
            LocalizedText("A szponzor", "The sponsor"),
            LocalizedText(
                "0 pont, ${it.sips} korty. Mások sikerét támogatta.",
                "No points, ${it.sips} sips. Funded everyone else’s success.",
            ),
        )
    },
    Rule({ it.lostPoints > 0 }) {
        Nickname(
            LocalizedText("A lyukas zseb", "Hole in the pocket"),
            LocalizedText(
                "${it.lostPoints} pontot hullajtott el útközben.",
                "Dropped ${it.lostPoints} along the way.",
            ),
        )
    },
    Rule({ it.wins == 1 }) {
        Nickname(
            LocalizedText("Az egyslágeres", "The one-hit wonder"),
            LocalizedText(
                "Egyetlen győzelem, amit egy évig fog emlegetni.",
                "A single win, to be mentioned for a year.",
            ),
        )
    },
    Rule({ it.blanks > 1 }) {
        Nickname(
            LocalizedText("A szellem", "The ghost"),
            LocalizedText(
                "${it.blanks} játékban nulla pont. Volt, aki látta?",
                "No points in ${it.blanks} games. Did anyone see them?",
            ),
        )
    },
    Rule({ it.games < top { r -> r.games } }) {
        Nickname(
            LocalizedText("A díszvendég", "The guest star"),
            LocalizedText(
                "Csak ${it.games} játékra ugrott be. A többit sajtótájékoztatón töltötte.",
                "Dropped in for ${it.games} only. The rest was press interviews.",
            ),
        )
    },
    Rule({ it.sips == 0 && top { r -> r.sips } > 2 }) {
        Nickname(
            LocalizedText("A sivatagi teve", "The camel"),
            LocalizedText(
                "Nulla korty. Vagy tartalékol, vagy nagyon ügyes.",
                "Zero sips. Either saving up or very skilled.",
            ),
        )
    },
    Rule({ it.points in 1..2 }) {
        Nickname(
            LocalizedText("A minimalista", "The minimalist"),
            LocalizedText(
                "Összesen ${it.points}. Pont annyi, hogy ne nulla legyen.",
                "A total of ${it.points}. Just enough not to be zero.",
            ),
        )
    },
    Rule({ it.sips == 1 }) {
        Nickname(
            LocalizedText("A kóstoló", "The taster"),
            LocalizedText(
                "Egy korty az egész bulin. A sommelier is többet iszik.",
                "One sip all party. Sommeliers drink more.",
            ),
        )
    },
)

/** For those whose numbers tell nothing yet. */
private val Quiet = listOf(
    Nickname(
        LocalizedText("A titkosügynök", "The secret agent"),
        LocalizedText("Semmi feltűnő. Pont ettől feltűnő.", "Nothing unusual. Which is unusual."),
    ),
    Nickname(
        LocalizedText("A rejtély", "The mystery"),
        LocalizedText("A statisztika ránézett, és megvonta a vállát.", "The statistics took one look and shrugged."),
    ),
    Nickname(
        LocalizedText("Az arany középút", "The golden mean"),
        LocalizedText(
            "Se túl sok, se túl kevés. A svájciak büszkék lennének.",
            "Not too much, not too little. Switzerland is proud.",
        ),
    ),
    Nickname(
        LocalizedText("A főszerkesztő", "The editor"),
        LocalizedText("Nem a pontokért jött, hanem a sztorikért.", "Not here for the points but for the stories."),
    ),
    Nickname(
        LocalizedText("A nyugalom szigete", "The island of calm"),
        LocalizedText(
            "Körülötte dőlt a világ, a számai meg se rezdültek.",
            "Chaos all around, and not one number moved.",
        ),
    ),
    Nickname(
        LocalizedText("A bemelegítő", "The warm-up act"),
        LocalizedText("Még csak most kezdi. Állítólag.", "Only just getting started. Allegedly."),
    ),
    Nickname(
        LocalizedText("A koronatanú", "The star witness"),
        LocalizedText("Mindent látott, és semmit nem fog elfelejteni.", "Saw everything and will forget nothing."),
    ),
    Nickname(
        LocalizedText("A sötét ló", "The dark horse"),
        LocalizedText(
            "Senki nem figyelt rá. Következő játéknál érdemes.",
            "Nobody was watching. Next game, somebody should.",
        ),
    ),
)

/** A nickname for everybody, no two alike while there are enough of them. */
internal fun nicknames(night: Night): Map<String, Nickname> {
    val left = night.standings().toMap().toMutableMap()
    val given = mutableMapOf<String, Nickname>()
    Rules.forEach { rule ->
        val name = left.entries.firstOrNull { rule.fits(night, it.value) }?.key ?: return@forEach
        given[name] = rule.name(left.getValue(name))
        left -= name
    }
    // Where the quiet ones start depends on the company, so it is not always the same word.
    val start = night.keys.sumOf { it.length } + night.values.sumOf { it.games }
    left.keys.forEachIndexed { index, name -> given[name] = Quiet[(start + index) % Quiet.size] }
    return given
}
