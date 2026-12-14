package hu.partygames.core.content

import hu.partygames.core.model.OwnCard
import kotlin.random.Random

private class Place(val hu: String, val en: String)

/**
 * Something one can do, in the two forms the games ask for. Hungarian moves the prefix of a verb about, so
 * both are written out instead of being made by rule.
 *
 * @param done as in "Én még soha nem …".
 * @param does as in "Ki a legvalószínűbb, hogy …?".
 */
private class Deed(val done: String, val does: String, val doneEn: String, val doesEn: String, val places: List<Place>)

private fun at(hu: String, en: String) = Place(hu, en)

private val cinema = at("moziban", "at the cinema")
private val train = at("a vonaton", "on a train")
private val meeting = at("egy értekezleten", "in a meeting")
private val wedding = at("egy esküvőn", "at a wedding")
private val restaurant = at("egy étteremben", "in a restaurant")
private val shop = at("egy boltban", "in a shop")
private val party = at("egy bulin", "at a party")
private val date = at("egy randin", "on a date")
private val family = at("egy családi ebéden", "at a family lunch")
private val library = at("a könyvtárban", "in the library")
private val lift = at("a liftben", "in a lift")
private val taxi = at("egy taxiban", "in a taxi")
private val street = at("az utca közepén", "in the middle of the street")

private val deeds = listOf(
    Deed(
        "aludtam el",
        "elalszik",
        "fallen asleep",
        "fall asleep",
        listOf(cinema, train, meeting, wedding, at("a fogorvosnál", "at the dentist's")),
    ),
    Deed(
        "énekeltem hangosan",
        "hangosan énekel",
        "sung out loud",
        "sing out loud",
        listOf(at("a villamoson", "on a tram"), shop, lift, restaurant, library),
    ),
    Deed(
        "nevettem el magam",
        "elneveti magát",
        "burst out laughing",
        "burst out laughing",
        listOf(meeting, library, wedding, at("egy komoly beszélgetés közben", "during a serious talk")),
    ),
    Deed(
        "tévedtem el",
        "eltéved",
        "got lost",
        "get lost",
        listOf(
            at("egy bevásárlóközpontban", "in a shopping centre"),
            at("egy parkolóházban", "in a car park"),
            at("egy fesztiválon", "at a festival"),
            at("egy kórházban", "in a hospital"),
        ),
    ),
    Deed(
        "felejtettem el fizetni",
        "elfelejt fizetni",
        "forgotten to pay",
        "forget to pay",
        listOf(at("egy kávézóban", "at a café"), at("a benzinkúton", "at a petrol station"), restaurant, taxi),
    ),
    Deed(
        "hagytam ott egy esernyőt",
        "otthagy egy esernyőt",
        "left an umbrella behind",
        "leave an umbrella behind",
        listOf(train, restaurant, cinema, taxi),
    ),
    Deed(
        "estem hasra",
        "hasra esik",
        "fallen flat on my face",
        "fall flat on their face",
        listOf(street, at("a lépcsőn", "on the stairs"), at("a táncparketten", "on the dance floor"), wedding),
    ),
    Deed(
        "sírtam el magam",
        "elsírja magát",
        "burst into tears",
        "burst into tears",
        listOf(cinema, wedding, at("a repülőn", "on a plane"), shop),
    ),
    Deed(
        "kezdtem el táncolni",
        "táncolni kezd",
        "started dancing",
        "start dancing",
        listOf(shop, at("a buszmegállóban", "at a bus stop"), at("az irodában", "at the office"), lift),
    ),
    Deed(
        "integettem vissza egy idegennek",
        "visszaint egy idegennek",
        "waved back at a stranger",
        "wave back at a stranger",
        listOf(
            at("az utcán", "in the street"),
            at("a strandon", "on the beach"),
            party,
            at("a reptéren", "at an airport"),
        ),
    ),
    Deed(
        "nassoltam titokban",
        "titokban nassol",
        "secretly had a snack",
        "secretly have a snack",
        listOf(meeting, library, at("egy előadáson", "during a lecture"), at("az edzőteremben", "at the gym")),
    ),
    Deed(
        "szólítottam rossz néven valakit",
        "rossz néven szólít valakit",
        "called someone by the wrong name",
        "call someone by the wrong name",
        listOf(party, date, family, at("a munkahelyen", "at work")),
    ),
    Deed(
        "jelentem meg pizsamában",
        "pizsamában jelenik meg",
        "turned up in pyjamas",
        "turn up in pyjamas",
        listOf(shop, at("egy videóhíváson", "on a video call"), at("a postán", "at the post office"), party),
    ),
    Deed(
        "kezdtem el vitatkozni",
        "vitatkozni kezd",
        "started an argument",
        "start an argument",
        listOf(at("sorban állás közben", "in a queue"), at("társasozás közben", "over a board game"), taxi, family),
    ),
    Deed(
        "rendeltem túl sok ételt",
        "túl sok ételt rendel",
        "ordered far too much food",
        "order far too much food",
        listOf(restaurant, date, at("hajnalban", "in the middle of the night"), at("egy büfében", "at a snack bar")),
    ),
    Deed(
        "léptem le köszönés nélkül",
        "köszönés nélkül lép le",
        "slipped away without saying goodbye",
        "slip away without saying goodbye",
        listOf(
            at("egy buliból", "from a party"),
            at("egy esküvőről", "from a wedding"),
            at("egy családi ebédről", "from a family lunch"),
            at("egy értekezletről", "from a meeting"),
        ),
    ),
    Deed(
        "késtem el",
        "elkésik",
        "been late",
        "be late",
        listOf(
            at("egy esküvőről", "for a wedding"),
            at("egy vizsgáról", "for an exam"),
            at("egy randiról", "for a date"),
            at("egy állásinterjúról", "for a job interview"),
        ),
    ),
    Deed(
        "tettem úgy, mintha értenék a témához",
        "úgy tesz, mintha értene a témához",
        "pretended to know all about it",
        "pretend to know all about it",
        listOf(date, meeting, at("egy vizsgán", "in an exam"), at("egy borkóstolón", "at a wine tasting")),
    ),
)

/**
 * Makes new cards on the phone itself, without internet or AI, by putting things to do and places
 * together. Only pairs written down here are made, so that every sentence reads well.
 */
object CardMaker {
    private val shapes: Map<String, (Deed, Place) -> OwnCard> = mapOf(
        "never-have-i-ever" to { deed, place ->
            OwnCard(
                "Én még soha nem ${deed.done} ${place.hu}.",
                en = "Never have I ever ${deed.doneEn} ${place.en}.",
            )
        },
        "most-likely" to { deed, place ->
            OwnCard(
                "Ki a legvalószínűbb, hogy ${deed.does} ${place.hu}?",
                en = "Who is most likely to ${deed.doesEn} ${place.en}?",
            )
        },
    )

    fun knows(deck: String) = deck in shapes

    /** Up to [count] cards whose text is not in [have], each about something else as long as that goes. */
    fun make(deck: String, count: Int, have: Set<String>, random: Random = Random): List<OwnCard> {
        val shape = shapes[deck] ?: return emptyList()
        val fresh = deeds.shuffled(random).map { deed ->
            deed.places.shuffled(random).map { shape(deed, it) }.filterNot { it.text in have }
        }
        val rounds = fresh.maxOf { it.size }
        return (0 until rounds).flatMap { round -> fresh.mapNotNull { it.getOrNull(round) } }.take(count)
    }
}
