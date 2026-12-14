package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.model.PlayerId
import kotlin.random.Random

private const val PORTS = 6
private const val REEFS = 11
private const val PORTS_TO_WIN = 5
private const val REEFS_TO_LOSE = 6
private const val CHIEF_DANGER = 3
private const val VETO_FROM = 5
private const val DRIFT_LIMIT = 3
private const val DRAW = 3
private const val BOTH_TERMS_ABOVE = 5

/** A map card: a harbour is good for the loyal crew, a reef for the traitors. */
private fun card(harbour: Boolean) = if (harbour) text("Kikötő", "Harbour") else text("Zátony", "Reef")

data class LawData(
    val traitors: Set<PlayerId>,
    val chief: PlayerId,
    val deck: List<Boolean>,
    /** The captain of the current turn. */
    val captain: PlayerId,
    /** Whose turn it was in the normal order; a chosen captain does not move it. */
    val regular: PlayerId,
    val discard: List<Boolean> = emptyList(),
    val hand: List<Boolean> = emptyList(),
    val harbours: Int = 0,
    val reefs: Int = 0,
    /** Failed elections in a row. */
    val drift: Int = 0,
    val mate: PlayerId? = null,
    val lastCaptain: PlayerId? = null,
    val lastMate: PlayerId? = null,
    val votes: Map<PlayerId, Boolean> = emptyMap(),
    val marooned: Set<PlayerId> = emptySet(),
    val investigated: Set<PlayerId> = emptySet(),
    val chosen: PlayerId? = null,
    val pending: Power? = null,
    val vetoRefused: Boolean = false,
    /** What a player has found out with a power. */
    val memo: Map<PlayerId, List<LocalizedText>> = emptyMap(),
    val news: LocalizedText? = null,
    val loyalWon: Boolean = false,
    /** Numbers the steps, so that a repeated one counts as new. */
    val moves: Int = 0,
) {
    val approved: Boolean get() = votes.values.count { it } * 2 > votes.size
}

private fun TableState<LawData>.kind() = step.substringBefore(':')

private fun TableState<LawData>.to(kind: String, data: LawData = this.data) =
    copy(data = data.copy(moves = data.moves + 1), step = "$kind:${data.moves}")

private fun TableState<LawData>.alive() = ids - data.marooned

private fun TableState<LawData>.eligible() = alive().filter {
    it != data.captain && it != data.lastMate && (it != data.lastCaptain || alive().size <= BOTH_TERMS_ABOVE)
}

/** Whom the captain may use the power on. */
private fun TableState<LawData>.targets() = (alive() - data.captain).filter {
    data.pending != Power.INVESTIGATE || it !in data.investigated
}

/** Enough cards to draw from: the discarded ones are shuffled back in. */
private fun LawData.stocked(random: Random): LawData =
    if (deck.size >= DRAW) this else copy(deck = (deck + discard).shuffled(random), discard = emptyList())

/** Puts a map card into effect. */
private fun LawData.sail(harbour: Boolean): LawData =
    if (harbour) copy(harbours = harbours + 1) else copy(reefs = reefs + 1)

private fun TableState<LawData>.nextCaptain(data: LawData): Transition<TableState<LawData>> {
    val cleared = data.copy(mate = null, hand = emptyList(), news = null, vetoRefused = false, chosen = null)
    val chosen = data.chosen?.takeIf { it !in data.marooned }
    if (chosen != null) return to("nominate", cleared.copy(captain = chosen)).becomes()
    val seat = ids.indexOf(data.regular)
    val next = (1..ids.size).map { ids[(seat + it) % ids.size] }.first { it !in data.marooned }
    return to("nominate", cleared.copy(captain = next, regular = next)).becomes()
}

/** Too many failed elections: the ship drifts and the top card takes effect by itself. */
private fun TableState<LawData>.drifted(data: LawData, random: Random): Transition<TableState<LawData>> {
    val stocked = data.stocked(random)
    val harbour = stocked.deck.first()
    val news = text("Sodródás: ${card(harbour).hu}", "Adrift: ${card(harbour).en}")
    val next = stocked.sail(harbour).copy(
        deck = stocked.deck.drop(1),
        drift = 0,
        lastCaptain = null,
        lastMate = null,
        pending = null,
        news = news,
    )
    return to("policy", next).becomes()
}

private fun TableState<LawData>.failedTurn(data: LawData, random: Random): Transition<TableState<LawData>> {
    val drift = data.drift + 1
    return if (drift >= DRIFT_LIMIT) drifted(data, random) else nextCaptain(data.copy(drift = drift))
}

/**
 * Traitors, law mode: the captain proposes a first mate, everybody votes, the two of them secretly pick
 * a map card. Steps: "roles", "nominate", "vote", "votes", "discard", "enact", "veto", "policy", "power",
 * "after", "end"; each is followed by its running number.
 */
@Suppress("TooManyFunctions") // One function per hook of the template and per screen.
class TraitorsLaw : TableGame<LawData>() {
    override val meta = meta("traitors-law", TRAITORS_MIN, TRAITORS_MAX)
    override val rules = schema()

    override fun deal(context: SetupContext): Pair<LawData, Int> {
        val traitors = drawTraitors(context)
        val deck = (List(PORTS) { true } + List(REEFS) { false }).shuffled(context.random)
        val captain = context.players.random(context.random).id
        return LawData(traitors.toSet(), traitors.first(), deck, captain, captain) to 1
    }

    override fun open(state: TableState<LawData>, context: ReduceContext) = Opening(state.data, "roles:0")

    override fun expected(state: TableState<LawData>): Set<PlayerId> = when (state.kind()) {
        "roles" -> state.ids.toSet()
        "vote" -> state.alive().toSet()
        "nominate", "discard", "veto", "power" -> setOf(state.data.captain)
        "enact" -> setOfNotNull(state.data.mate)
        else -> emptySet()
    }

    private fun mateOptions(state: TableState<LawData>): List<LocalizedText> {
        val veto = state.data.reefs >= VETO_FROM && !state.data.vetoRefused
        return state.data.hand.map(::card) + listOfNotNull(if (veto) text("Vétót kérek", "I ask for a veto") else null)
    }

    private fun optionCount(state: TableState<LawData>): Int = when (state.kind()) {
        "nominate" -> state.eligible().size
        "vote", "veto" -> 2
        "discard" -> state.data.hand.size
        "enact" -> mateOptions(state).size
        "power" -> if (state.data.pending == Power.PEEK) 1 else state.targets().size
        else -> 1
    }

    override fun accepts(state: TableState<LawData>, player: PlayerId, values: List<String>): Boolean =
        values.choice(optionCount(state)) != null

    override fun resolve(state: TableState<LawData>, context: ReduceContext): Transition<TableState<LawData>> {
        val data = state.data

        // Whoever was not waited for gets a random choice.
        fun pick(player: PlayerId): Int =
            state.inputs[player]?.first()?.toInt() ?: context.random.nextInt(optionCount(state))
        return when (state.kind()) {
            "roles" -> state.to("nominate").becomes()

            "nominate" -> state.to("vote", data.copy(mate = state.eligible()[pick(data.captain)])).becomes()

            "vote" -> {
                val votes = state.inputs.mapValues { it.value.first() == "0" }
                state.to("votes", data.copy(votes = votes)).becomes()
            }

            "discard" -> {
                val index = pick(data.captain)
                val next = data.copy(
                    hand = data.hand.filterIndexed { at, _ -> at != index },
                    discard = data.discard + data.hand[index],
                )
                state.to("enact", next).becomes()
            }

            "enact" -> enact(state, pick(data.mate!!))

            "veto" -> if (state.inputs[data.captain]?.first() == "0") {
                state.failedTurn(data.copy(discard = data.discard + data.hand, hand = emptyList()), context.random)
            } else {
                state.to("enact", data.copy(vetoRefused = true)).becomes()
            }

            else -> usePower(state, pick(data.captain))
        }
    }

    private fun enact(state: TableState<LawData>, index: Int): Transition<TableState<LawData>> {
        val data = state.data
        if (index >= data.hand.size) return state.to("veto").becomes()
        val harbour = data.hand[index]
        val sailed = data.sail(harbour)
        val next = sailed.copy(
            hand = emptyList(),
            discard = data.discard + data.hand.filterIndexed { at, _ -> at != index },
            pending = if (harbour) null else power(state.players.size, sailed.reefs),
            news = text("A térképre került: ${card(harbour).hu}", "On the map: ${card(harbour).en}"),
        )
        return state.to("policy", next).becomes()
    }

    private fun usePower(state: TableState<LawData>, index: Int): Transition<TableState<LawData>> {
        val data = state.data
        val captain = data.captain
        if (data.pending == Power.PEEK) return state.to("after", data.copy(pending = null, news = null)).becomes()
        val target = state.targets()[index]
        val name = state.name(target)
        val done = data.copy(pending = null)
        return when (data.pending) {
            Power.INVESTIGATE -> {
                val found = if (target in data.traitors) {
                    text("$name áruló!", "$name is a traitor!")
                } else {
                    text("$name hűséges.", "$name is loyal.")
                }
                val next = done.copy(
                    investigated = data.investigated + target,
                    memo = data.memo + (captain to data.memo[captain].orEmpty() + found),
                    news = text("A kapitány átvizsgálta: $name", "The captain searched: $name"),
                )
                state.to("after", next).becomes()
            }

            Power.SPECIAL -> state.nextCaptain(done.copy(chosen = target))

            else -> {
                val news = text("$name a lakatlan szigeten maradt.", "$name is left on a desert island.")
                val next = done.copy(marooned = data.marooned + target, news = news)
                if (target == data.chief) {
                    state.sideWins(next.copy(loyalWon = true), "end:${data.moves}", data.traitors, loyalWon = true)
                } else {
                    state.to("after", next).becomes()
                }
            }
        }
    }

    override fun proceed(state: TableState<LawData>, context: ReduceContext): Transition<TableState<LawData>>? {
        val data = state.data
        return when (state.kind()) {
            "votes" -> afterVote(state, context.random)

            "policy" -> when {
                data.harbours >= PORTS_TO_WIN -> end(state, loyalWon = true)
                data.reefs >= REEFS_TO_LOSE -> end(state, loyalWon = false)
                data.pending != null -> state.to("power").becomes()
                else -> state.nextCaptain(data)
            }

            "after" -> state.nextCaptain(data)

            "end" -> state.copy(finished = true).becomes()

            else -> null
        }
    }

    private fun end(state: TableState<LawData>, loyalWon: Boolean) = state.sideWins(
        state.data.copy(loyalWon = loyalWon),
        "end:${state.data.moves}",
        state.data.traitors,
        loyalWon,
    )

    private fun afterVote(state: TableState<LawData>, random: Random): Transition<TableState<LawData>> {
        val data = state.data
        return when {
            !data.approved -> state.failedTurn(data, random)

            data.reefs >= CHIEF_DANGER && data.mate == data.chief -> end(state, loyalWon = false)

            else -> {
                val stocked = data.stocked(random)
                val next = stocked.copy(
                    deck = stocked.deck.drop(DRAW),
                    hand = stocked.deck.take(DRAW),
                    drift = 0,
                    lastCaptain = data.captain,
                    lastMate = data.mate,
                )
                state.to("discard", next).becomes()
            }
        }
    }

    private fun secretOf(state: TableState<LawData>, player: PlayerId): List<LocalizedText> {
        val data = state.data
        val others = data.traitors - player
        val chief = state.name(data.chief)
        // In a small crew the chief knows the other traitor; in a big one only the others know the chief.
        val role = when {
            player == data.chief && state.players.size <= 6 -> text(
                "Te vagy a kalózvezér! Társad: ${state.names(others)}",
                "You are the pirate chief! With you: ${state.names(others)}",
            )

            player == data.chief -> text(
                "Te vagy a kalózvezér! Nem tudod, kik a társaid.",
                "You are the pirate chief! You do not know your crew.",
            )

            player in data.traitors -> text(
                "Áruló vagy! A vezér: $chief. Árulók: ${state.names(data.traitors)}",
                "You are a traitor! The chief: $chief. Traitors: ${state.names(data.traitors)}",
            )

            else -> text("Hűséges vagy.", "You are loyal.")
        }
        val peek = data.deck.take(DRAW)
        val top = if (player == data.captain && state.kind() == "power" && data.pending == Power.PEEK) {
            text(
                "A pakli teteje: ${peek.joinToString { card(it).hu }}",
                "Top of the deck: ${peek.joinToString { card(it).en }}",
            )
        } else {
            null
        }
        return listOfNotNull(role, top) + data.memo[player].orEmpty()
    }

    private fun status(state: TableState<LawData>): LocalizedText {
        val data = state.data
        val out = data.marooned.takeIf { it.isNotEmpty() }?.let { state.names(it) }
        val ports = "${data.harbours}/$PORTS_TO_WIN"
        val reefs = "${data.reefs}/$REEFS_TO_LOSE"
        val drift = "${data.drift}/$DRIFT_LIMIT"
        val danger = data.reefs >= CHIEF_DANGER
        return text(
            "Kikötő $ports · Zátony $reefs · Leszavazás $drift" +
                out?.let { "\nA szigeten: $it" }.orEmpty() +
                if (danger) "\nVigyázat: ha a vezér lesz a kormányos, az árulók nyernek!" else "",
            "Harbours $ports · Reefs $reefs · Failed votes $drift" +
                out?.let { "\nMarooned: $it" }.orEmpty() +
                if (danger) "\nBeware: the traitors win if the chief becomes first mate!" else "",
        )
    }

    private fun picks(state: TableState<LawData>, viewer: PlayerId?, player: PlayerId?, options: List<LocalizedText>) =
        if (viewer != null && viewer == player && viewer in expected(state)) Task.Pick(options) else null

    private fun election(state: TableState<LawData>, viewer: PlayerId?, view: TableView): TableView {
        val captain = state.name(state.data.captain)
        val mate = state.data.mate?.let { state.name(it) }.orEmpty()
        return when (state.kind()) {
            "nominate" -> view.copy(
                title = text("$captain a kapitány", "$captain is the captain"),
                info = text("Kormányost jelöl.", "Picking a first mate."),
                task = picks(state, viewer, state.data.captain, state.eligible().map { same(state.name(it)) }),
            )

            "vote" -> view.copy(
                title = text("$captain és $mate?", "$captain and $mate?"),
                info = text("Mehet ez a páros?", "Do these two take the helm?"),
                task = viewer?.takeIf { it !in state.data.marooned }
                    ?.let { Task.Pick(listOf(text("Igen", "Yes"), text("Nem", "No"))) },
            )

            else -> {
                val yes = state.data.votes.filterValues { it }.keys
                val no = state.data.votes.keys - yes
                view.copy(
                    title = if (state.data.approved) {
                        text("Megszavazva: $captain és $mate", "Elected: $captain and $mate")
                    } else {
                        text("Leszavazva: $captain és $mate", "Voted down: $captain and $mate")
                    },
                    board = listOf(
                        Line(
                            text(
                                "Igen: ${state.names(yes).ifEmpty {
                                    "–"
                                }}",
                                "Yes: ${state.names(yes).ifEmpty { "–" }}",
                            ),
                        ),
                        Line(text("Nem: ${state.names(no).ifEmpty { "–" }}", "No: ${state.names(no).ifEmpty { "–" }}")),
                    ),
                )
            }
        }
    }

    private fun cards(state: TableState<LawData>, viewer: PlayerId?, view: TableView): TableView {
        val data = state.data
        val captain = state.name(data.captain)
        val mate = state.name(data.mate!!)
        return when (state.kind()) {
            "discard" -> view.copy(
                title = text("$captain lapot dob el", "$captain discards a card"),
                info = text("A másik kettő a kormányoshoz kerül.", "The other two go to the first mate."),
                task = picks(state, viewer, data.captain, data.hand.map(::card))
                    ?.let {
                        Task.Pick(it.options.map { option -> text("Eldobom: ${option.hu}", "Bin: ${option.en}") })
                    },
            )

            "enact" -> view.copy(
                title = text("$mate térképet választ", "$mate picks the map"),
                info = if (data.vetoRefused) text("A vétót elutasították.", "The veto was refused.") else null,
                task = picks(state, viewer, data.mate, mateOptions(state)),
            )

            else -> view.copy(
                title = text("$mate vétót kér", "$mate asks for a veto"),
                info = text("$captain dönt.", "$captain decides."),
                task = picks(
                    state,
                    viewer,
                    data.captain,
                    listOf(text("Elfogadom: mindkét lap megy", "Accept: bin both"), text("Elutasítom", "Refuse")),
                ),
            )
        }
    }

    private fun powerTitle(power: Power?) = when (power) {
        Power.PEEK -> text("megnézi a pakli tetejét", "looks at the top of the deck")
        Power.INVESTIGATE -> text("átvizsgál valakit", "searches somebody")
        Power.SPECIAL -> text("kijelöli a következő kapitányt", "names the next captain")
        else -> text("szigeten hagy valakit", "maroons somebody")
    }

    private fun powers(state: TableState<LawData>, viewer: PlayerId?, view: TableView): TableView {
        val captain = state.name(state.data.captain)
        val power = powerTitle(state.data.pending)
        val options = if (state.data.pending == Power.PEEK) {
            listOf(text("Megnéztem", "Seen it"))
        } else {
            state.targets().map { same(state.name(it)) }
        }
        return view.copy(
            title = text("$captain ${power.hu}", "$captain ${power.en}"),
            task = picks(state, viewer, state.data.captain, options),
        )
    }

    override fun render(state: TableState<LawData>, viewer: PlayerId?): TableView {
        val view = table(state).copy(
            secret = viewer?.let { secretOf(state, it) }.orEmpty(),
            status = status(state),
        )
        return when (state.kind()) {
            "roles" -> view.copy(title = text("Ki áruló?", "Who is a traitor?"), task = Ready)

            "nominate", "vote", "votes" -> election(state, viewer, view)

            "discard", "enact", "veto" -> cards(state, viewer, view)

            "power" -> powers(state, viewer, view)

            "policy", "after" -> view.copy(
                title = state.data.news ?: text("Tovább hajóznak", "They sail on"),
                info = text("Beszéljétek meg!", "Talk it over!"),
            )

            else -> view.copy(
                title = winnerTitle(state.data.loyalWon),
                info = state.data.news,
                board = state.sides(state.data.traitors, state.data.loyalWon, state.data.chief),
            )
        }
    }
}
