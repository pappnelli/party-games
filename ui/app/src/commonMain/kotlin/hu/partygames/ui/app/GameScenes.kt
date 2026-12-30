package hu.partygames.ui.app

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.ui.designsystem.City
import hu.partygames.ui.designsystem.Palette
import hu.partygames.ui.designsystem.Scene

/**
 * Every game has the lights of one city and a handful of figures that suit it. The first is its own: it stands
 * on its tile too; the others come and go behind the game.
 */
private val Scenes: Map<String, Scene> = mapOf(
    City.VEGAS to """
        spinner=swirl,dice,bulbs,disco,cocktail
        twenty-one=bulbs,five,three,dice,disco
        thirty-one=fan3,three,pairs,trophy
        makao=stack,fan3,sequence,pairs
        bluff=mask,fan3,lips,spy
    """,
    City.MONACO to """
        horse-race=horseshoe,flag,trophy,fan3
        tournament=trophy,star,flag,crowd
        president=bubbles,trophy,fan3,goblet
        rummy=sequence,fan3,stack,colors
        canasta=pairs,fan3,stack,sequence
    """,
    City.LONDON to """
        spy=spy,keyhole,map,camera,lantern
        insider=insider,mask,crowd,keyhole
        murderer=door,moon,dagger,lantern,keyhole
        alibi=cuffs,spy,keyhole,door
        one-night=moon,mask,lantern,door
    """,
    City.BERLIN to """
        bomb=spark,bolt,bulbs,crowd
        five-seconds=five,bolt,spark,megaphone
        fastest-hand=bolt,spark,five,buttons
        paranoia=blinds,keyhole,lips,spy
        provocateur=megaphone,lips,mask,spot
    """,
    City.TOKYO to """
        chameleon=lantern,mask,insider,colors
        hum=notes,vinyl,waves,lips
        emoji=smiley,star,talk,handset
        frequency=bars,waves,notes,either
        whose-photo=polaroid,camera,frame,smiley
        photo-challenge=camera,polaroid,spot,star
    """,
    City.NEWYORK to """
        song-association=vinyl,notes,disco,standup
        punchline=standup,smiley,spot,talk
        quiz=buttons,onebulb,globe,trophy
        doodle-duel=scribble,pencil,swords,colors
        quick-sketch=pencil,scribble,frame,colors
        telephone=handset,talk,pencil,scribble
    """,
    City.MIAMI to """
        most-likely=spot,crowd,star,trophy
        truth-or-dare=board,lips,bottle,bolt
        heads-up=forehead,smiley,star,onebulb
        would-you-rather=either,talk,swirl,smiley
        categories=ringlights,five,talk,bulbs
    """,
    City.IBIZA to """
        never-have-i-ever=cocktail,lips,bubbles,disco,bottle
        shades=colors,bars,swirl,frame
        lifeboat=lifebuoy,waves,megaphone,crowd
        harmony=waves,notes,talk,pairs
        out-of-context=bottle,talk,handset,lips
    """,
    City.PARIS to """
        ten-but=rose,lips,goblet,smiley
        red-flags=flag,rose,lips,cocktail
        know-me=keyhole,talk,polaroid,rose
        speed-friending=talk,rose,cocktail,smiley
        fake-artist=frame,pencil,mask,colors
        just-one=onebulb,talk,pencil,bulbs
    """,
    City.RIO to """
        activity=star,pencil,talk,standup
        air-draw=airheart,star,scribble,swirl
        herd=crowd,talk,smiley,megaphone
        bingo=bingo,talk,smiley,star
        party-board=dice,horseshoe,star,trophy
    """,
    City.MEXICO to """
        dark-humour=skull,smiley,standup,rose
        duel=swords,dagger,horseshoe,skull
        two-truths=three,mask,lips,insider
        traitors-quest=dagger,map,goblet,mask
        traitors-law=map,dagger,mask,megaphone
    """,
    City.BUDAPEST to """
        kings-cup=goblet,fan3,bubbles,trophy
        bus=nightbus,fan3,map,goblet
        cup-night=cups,bubbles,star,trophy
        country-city=globe,map,pencil,nightbus
        who-said-it=lips,talk,mask,handset
    """,
).flatMap { (city, games) ->
    games.trimIndent().trim().lines().map { line ->
        val (game, figures) = line.split('=')
        val names = figures.split(',')
        game to Scene(city, names.first(), names.drop(1))
    }
}.toMap()

/** Games known under another name on real cards or on several phones. */
private val OtherNames = listOf("-table", "-companion", "-puzzle")

internal fun baseName(game: String) = OtherNames.fold(game) { name, end -> name.removeSuffix(end) }

/** What stands behind a game, from its setup to its results. */
internal fun playScene(game: String): Scene =
    Scenes[baseName(game)] ?: Scene(City.MIAMI, "disco", listOf("bulbs", "star", "cocktail"))

/** The cities in an order of their own at every start; the evening travels through them. */
@Stable
class Tour(cities: List<City> = City.entries.shuffled()) {
    private val route = cities
    private var stop by mutableStateOf(0)

    /** On to the next city, after every game. */
    fun next() {
        stop++
    }

    val city: City get() = route[stop % route.size]
}

/** What a page stands in: around a game its own figures, everywhere else a city of the tour. */
internal fun Tour.sceneOf(screen: Screen, game: String): Scene = when (screen) {
    Screen.GAME_SETUP, Screen.ROOM_GAME, Screen.PLAYING, Screen.RESULTS -> playScene(game)
    else -> Scene(city)
}

/** A player's own light, the same on every screen: by seat on one phone, by name in a room. */
internal val PlayerId.light
    get() = Palette.lights[(value.removePrefix("p").toIntOrNull() ?: value.hashCode()).mod(Palette.lights.size)]

internal val Player.light get() = id.light
