package hu.partygames.games.online.table

import hu.partygames.core.content.LocalizedText
import hu.partygames.core.engine.ReduceContext
import hu.partygames.core.engine.RuleSetting
import hu.partygames.core.engine.SetupContext
import hu.partygames.core.engine.Transition
import hu.partygames.core.engine.penalties
import hu.partygames.core.model.PlayerId
import kotlin.random.Random

private const val CENTER = 3
private const val DEATH_VOTES = 2
private const val TANNER_POINTS = 2
private const val MIN_PAUSE = 5
private const val MAX_PAUSE = 10

/** The centre cards a seer may look at, two at a time. */
private val CenterPairs = listOf(0 to 1, 0 to 2, 1 to 2)

enum class NightRole(val title: LocalizedText, val hint: LocalizedText) {
    WOLF(
        text("Vérfarkas", "Werewolf"),
        text("Ne bukj le! Ha egyedül vagy, megnézhetsz egy középső lapot.", "Stay hidden! Alone, peek at a card."),
    ),
    SEER(text("Látó", "Seer"), text("Nézd meg valaki lapját, vagy két középső lapot.", "See a card, or two.")),
    ROBBER(text("Rabló", "Robber"), text("Elcserélheted a lapod valakiével.", "You may swap with someone.")),
    TROUBLEMAKER(text("Bajkeverő", "Troublemaker"), text("Cseréld meg két másik lapját.", "Swap two others' cards.")),
    VILLAGER(text("Falusi", "Villager"), text("Találd meg a vérfarkast!", "Find the werewolf!")),
    INSOMNIAC(text("Álmatlan", "Insomniac"), text("Hajnalban megnézed a lapod.", "You check your card at dawn.")),
    DRUNK(text("Részeges", "Drunk"), text("Cserélj egy középső lappal, vakon.", "Swap with a centre card, blind.")),
    MINION(text("Csatlós", "Minion"), text("A farkasoknak segítesz.", "You help the wolves.")),
    TANNER(text("Bolond", "Fool"), text("Akkor nyersz, ha téged szavaznak ki.", "You win if you are voted out.")),
    HUNTER(
        text("Vadász", "Hunter"),
        text("Ha téged szavaznak ki, akire te szavaztál, veled megy.", "Voted out, you take your pick with you."),
    ),
    MASON(text("Szabadkőműves", "Mason"), text("Ismeritek egymást.", "The masons know each other.")),
}

private val BasicCards = listOf(
    NightRole.WOLF,
    NightRole.WOLF,
    NightRole.SEER,
    NightRole.ROBBER,
    NightRole.TROUBLEMAKER,
    NightRole.VILLAGER,
    NightRole.INSOMNIAC,
    NightRole.DRUNK,
    NightRole.MINION,
    NightRole.TANNER,
    NightRole.VILLAGER,
    NightRole.VILLAGER,
    NightRole.VILLAGER,
)

/** With the extra roles; the masons come as a pair even at the smallest table. */
private val ExtraCards = listOf(
    NightRole.WOLF,
    NightRole.WOLF,
    NightRole.SEER,
    NightRole.ROBBER,
    NightRole.MASON,
    NightRole.MASON,
    NightRole.HUNTER,
    NightRole.TROUBLEMAKER,
    NightRole.INSOMNIAC,
    NightRole.DRUNK,
    NightRole.MINION,
    NightRole.TANNER,
    NightRole.VILLAGER,
)

/** The cards in play for [players] people: three more than that. */
internal fun nightCards(players: Int, extras: Boolean = false): List<NightRole> =
    (if (extras) ExtraCards else BasicCards).take(players + CENTER)

data class NightData(
    val seconds: Int,
    /** The card each player was dealt. */
    val dealt: Map<PlayerId, NightRole> = emptyMap(),
    /** The card each player holds after the night. */
    val held: Map<PlayerId, NightRole> = emptyMap(),
    val center: List<NightRole> = emptyList(),
    /** What each player learnt during the night. */
    val notes: Map<PlayerId, LocalizedText> = emptyMap(),
    val votes: Map<PlayerId, PlayerId> = emptyMap(),
    val dead: Set<PlayerId> = emptySet(),
    val winners: Set<PlayerId> = emptySet(),
    /** The phone calls the roles one by one instead of everyone moving at once. */
    val narrated: Boolean = false,
    /** What the narrated roles chose, until the night is played out. */
    val moves: Map<PlayerId, List<String>> = emptyMap(),
    /** How long the phone waits for a role nobody holds. */
    val pause: Int = 0,
    /** The Hunter and the Masons are in the deck. */
    val extras: Boolean = false,
)

/** The cards while the night is being played out. */
private class Night(val state: TableState<NightData>) {
    val held = state.data.dealt.toMutableMap()
    val center = state.data.center.toMutableList()
    val notes = mutableMapOf<PlayerId, LocalizedText>()

    private fun others(player: PlayerId) = state.ids - player

    private fun choice(player: PlayerId) = state.inputs[player]?.firstOrNull()?.toIntOrNull()

    private fun act(role: NightRole, action: (PlayerId) -> Unit) =
        state.ids.filter { state.data.dealt[it] == role }.forEach(action)

    private fun named(player: PlayerId, role: NightRole) = state.name(player).let { name ->
        text("$name: ${role.title.hu}", "$name: ${role.title.en}")
    }

    private fun peek(wolf: PlayerId) {
        val index = choice(wolf) ?: return
        val role = center[index]
        notes[wolf] = text("A középső lap: ${role.title.hu}", "The centre card: ${role.title.en}")
    }

    private fun see(seer: PlayerId) {
        val index = choice(seer) ?: return
        val others = others(seer)
        notes[seer] = if (index < others.size) {
            named(others[index], held.getValue(others[index]))
        } else {
            val (first, second) = CenterPairs[index - others.size]
            val a = center[first].title
            val b = center[second].title
            text("Középen: ${a.hu}, ${b.hu}", "In the centre: ${a.en}, ${b.en}")
        }
    }

    private fun rob(robber: PlayerId) {
        val victim = choice(robber)?.let { others(robber).getOrNull(it) } ?: return
        val loot = held.getValue(victim)
        held[victim] = held.getValue(robber)
        held[robber] = loot
        notes[robber] = text("Az új lapod: ${loot.title.hu}", "Your new card: ${loot.title.en}")
    }

    private fun swap(troublemaker: PlayerId) {
        val (a, b) = state.inputs[troublemaker]?.map { others(troublemaker)[it.toInt()] } ?: return
        val first = held.getValue(a)
        held[a] = held.getValue(b)
        held[b] = first
        val names = "${state.name(a)} + ${state.name(b)}"
        notes[troublemaker] = text("Megcserélted: $names", "You swapped: $names")
    }

    private fun drink(drunk: PlayerId) {
        val index = choice(drunk) ?: return
        val mine = held.getValue(drunk)
        held[drunk] = center[index]
        center[index] = mine
        notes[drunk] = text("Cseréltél a ${index + 1}. középső lappal.", "You took centre card ${index + 1}.")
    }

    private fun wake(insomniac: PlayerId) {
        val now = held.getValue(insomniac).title
        notes[insomniac] = text("Hajnalban a lapod: ${now.hu}", "At dawn your card is: ${now.en}")
    }

    /** The order of the night: each sees the cards as the ones before left them. */
    fun play(): NightData {
        act(NightRole.WOLF, ::peek)
        act(NightRole.SEER, ::see)
        act(NightRole.ROBBER, ::rob)
        act(NightRole.TROUBLEMAKER, ::swap)
        act(NightRole.DRUNK, ::drink)
        act(NightRole.INSOMNIAC, ::wake)
        return state.data.copy(held = held, center = center, notes = notes)
    }
}

/** A hunter who is voted out takes whoever they voted for along. */
internal fun withHunterShot(
    held: Map<PlayerId, NightRole>,
    dead: Set<PlayerId>,
    votes: Map<PlayerId, PlayerId>,
): Set<PlayerId> = dead + dead.filter { held[it] == NightRole.HUNTER }.mapNotNull { votes[it] }

/** Who wins with the cards as they ended up, once the [dead] are known. */
internal fun nightWinners(held: Map<PlayerId, NightRole>, dead: Set<PlayerId>): Set<PlayerId> {
    fun holders(vararg roles: NightRole) = held.filterValues { it in roles }.keys
    val wolves = holders(NightRole.WOLF)
    val fools = holders(NightRole.TANNER).intersect(dead)
    val village = held.keys - holders(NightRole.WOLF, NightRole.MINION, NightRole.TANNER)
    val wolfDied = wolves.any { it in dead }
    val team = when {
        wolfDied || (wolves.isEmpty() && dead.isEmpty()) -> village

        fools.isNotEmpty() -> emptySet()

        wolves.isNotEmpty() -> holders(NightRole.WOLF, NightRole.MINION)

        // Without wolves the minion wins if somebody else dies.
        else -> holders(NightRole.MINION) - dead
    }
    return team + fools
}

/**
 * One night, one vote: hidden cards, secret night moves on the phones, then talk and point.
 * Steps: "night", "talk", "vote", "reveal"; narrated: "cards" and "wake:N" in place of "night".
 */
@Suppress("TooManyFunctions") // One function per hook of the template and per screen.
class OneNight : TableGame<NightData>() {
    override val meta = meta("one-night", 3, 10)
    override val rules = schema(
        rounds(1, 3, 5, default = 3),
        RuleSetting.Choice(TableRules.SECONDS, listOf(180, 300, 480), 300),
        RuleSetting.Toggle(NightRules.NARRATED, false),
        RuleSetting.Toggle(NightRules.EXTRAS, false),
    )

    override fun deal(context: SetupContext): Pair<NightData, Int> {
        val data = NightData(
            context.rules.number(TableRules.SECONDS),
            narrated = context.rules.flag(NightRules.NARRATED),
            extras = context.rules.flag(NightRules.EXTRAS),
        )
        return data to context.rules.number(TableRules.ROUNDS)
    }

    override fun open(state: TableState<NightData>, context: ReduceContext) =
        Opening(shuffle(state, context.random), if (state.data.narrated) "cards" else "night")

    private fun shuffle(state: TableState<NightData>, random: Random): NightData {
        val cards = cardsOf(state).shuffled(random)
        val dealt = state.ids.zip(cards).toMap()
        val center = cards.drop(state.players.size)
        val data = state.data
        return NightData(data.seconds, dealt, dealt, center, narrated = data.narrated, extras = data.extras)
    }

    private fun cardsOf(state: TableState<NightData>) = nightCards(state.players.size, state.data.extras)

    /** The roles of this table that are called, whether or not a player holds them. */
    private fun called(state: TableState<NightData>) = cardsOf(state).toSet()
        .let { inPlay -> WakeOrder.filter { it in inPlay } }

    private fun waking(state: TableState<NightData>): NightRole? =
        state.step.substringAfter("wake:", "").toIntOrNull()?.let { called(state)[it] }

    private fun holders(state: TableState<NightData>, role: NightRole) =
        state.data.dealt.filterValues { it == role }.keys

    override fun expected(state: TableState<NightData>): Set<PlayerId> = when (state.step) {
        "night", "vote", "cards" -> state.ids.toSet()
        else -> waking(state)?.let { holders(state, it) }.orEmpty()
    }

    override fun proceed(state: TableState<NightData>, context: ReduceContext) = when {
        state.step == "talk" -> state.copy(step = "vote").becomes()

        // A role nobody holds: the phone waited long enough.
        waking(state) != null -> wake(state, state.step.substringAfter(':').toInt() + 1, context).becomes()

        else -> null
    }

    /** Calls the [index]th role, or plays the night out after the last one. */
    private fun wake(state: TableState<NightData>, index: Int, context: ReduceContext): TableState<NightData> {
        if (index < called(state).size) {
            val pause = context.random.nextInt(MIN_PAUSE, MAX_PAUSE)
            return state.copy(data = state.data.copy(pause = pause), step = "wake:$index")
        }
        val inputs = state.data.moves
        return state.copy(data = Night(state.copy(inputs = inputs)).play(), step = "talk")
    }

    private fun loneWolf(state: TableState<NightData>, player: PlayerId) =
        state.data.dealt.filterValues { it == NightRole.WOLF }.keys == setOf(player)

    private fun nightTask(state: TableState<NightData>, player: PlayerId): Task.Pick {
        val others = (state.ids - player).map { same(state.name(it)) }
        val center = List(CENTER) { text("${it + 1}. középső lap", "Centre card ${it + 1}") }
        return when (state.data.dealt.getValue(player)) {
            NightRole.WOLF -> if (loneWolf(state, player)) Task.Pick(center) else Ready

            NightRole.SEER -> Task.Pick(
                others + CenterPairs.map { (a, b) ->
                    text("Középső ${a + 1}. és ${b + 1}.", "Centre ${a + 1} and ${b + 1}")
                },
            )

            NightRole.ROBBER -> Task.Pick(others + text("Nem cserélek", "I keep mine"))

            NightRole.TROUBLEMAKER -> Task.Pick(others, count = 2)

            NightRole.DRUNK -> Task.Pick(center)

            else -> Ready
        }
    }

    override fun accepts(state: TableState<NightData>, player: PlayerId, values: List<String>): Boolean {
        if (state.step == "vote") return values.choice(state.players.size - 1) != null
        val task = if (state.step == "cards") Ready else nightTask(state, player)
        val chosen = values.mapNotNull { value -> value.toIntOrNull()?.takeIf { it in task.options.indices } }
        return chosen.size == task.count && chosen.distinct().size == task.count && values.size == task.count
    }

    override fun resolve(state: TableState<NightData>, context: ReduceContext): Transition<TableState<NightData>> =
        when (state.step) {
            "night" -> state.copy(data = Night(state).play(), step = "talk").becomes()

            "cards" -> wake(state, 0, context).becomes()

            "vote" -> judge(state)

            else -> {
                val moved = state.copy(data = state.data.copy(moves = state.data.moves + state.inputs))
                wake(moved, state.step.substringAfter(':').toInt() + 1, context).becomes()
            }
        }

    private fun judge(state: TableState<NightData>): Transition<TableState<NightData>> {
        val votes = state.inputs.mapValues { (voter, values) -> (state.ids - voter)[values.first().toInt()] }
        val most = votes.values.mostChosen()
        // With a single vote each nobody is voted out.
        val accused = most.filter { player -> votes.values.count { it == player } >= DEATH_VOTES }.toSet()
        val dead = withHunterShot(state.data.held, accused, votes)
        val winners = nightWinners(state.data.held, dead)
        val points = winners.associateWith { if (state.data.held[it] == NightRole.TANNER) TANNER_POINTS else 1 }
        return state.copy(data = state.data.copy(votes = votes, dead = dead, winners = winners), step = "reveal")
            .plus(points)
            .becomes(penalties(state.ids - winners, 1))
    }

    private fun secretOf(state: TableState<NightData>, player: PlayerId): List<LocalizedText> {
        val role = state.data.dealt.getValue(player)
        val card = text("A lapod: ${role.title.hu}. ${role.hint.hu}", "Your card: ${role.title.en}. ${role.hint.en}")
        val wolves = state.data.dealt.filterValues { it == NightRole.WOLF }.keys - player
        val pack = when {
            role != NightRole.WOLF && role != NightRole.MINION -> null
            wolves.isEmpty() -> text("Más farkas nincs a játékosok közt.", "No other wolf among the players.")
            else -> text("Farkas még: ${state.names(wolves)}", "Also a wolf: ${state.names(wolves)}")
        }
        return listOfNotNull(card, pack, lodge(state, player), state.data.notes[player])
    }

    /** What a mason learns: who the other one is. */
    private fun lodge(state: TableState<NightData>, player: PlayerId): LocalizedText? {
        val others = state.data.dealt.filterValues { it == NightRole.MASON }.keys - player
        return when {
            state.data.dealt[player] != NightRole.MASON -> null
            others.isEmpty() -> text("A játékosok közt nincs másik.", "No other mason among the players.")
            else -> text("Szabadkőműves még: ${state.names(others)}", "Also a mason: ${state.names(others)}")
        }
    }

    private fun inPlay(state: TableState<NightData>): LocalizedText {
        val cards = cardsOf(state).groupingBy { it }.eachCount()
        fun list(name: (NightRole) -> String) = cards.entries.joinToString { (role, count) ->
            if (count > 1) "$count× ${name(role)}" else name(role)
        }
        return text("Lapok: ${list { it.title.hu }}", "Cards: ${list { it.title.en }}")
    }

    override fun render(state: TableState<NightData>, viewer: PlayerId?): TableView {
        if (state.step == "reveal") return reveal(state)
        val view = table(state).copy(
            secret = viewer?.let { secretOf(state, it) }.orEmpty(),
            status = inPlay(state),
        )
        val role = waking(state)
        return when {
            state.step == "cards" -> view.copy(
                title = text("Nézd meg a lapod", "Look at your card"),
                info = text("Utána tedd a telefont középre.", "Then put the phone in the middle."),
                task = viewer?.let { Ready },
            )

            role != null -> {
                val mine = viewer != null && viewer in holders(state, role)
                view.copy(
                    title = wakeCall(role),
                    secret = if (mine) view.secret else emptyList(),
                    task = if (mine) nightTask(state, viewer) else null,
                    narration = wakeCall(role),
                    direct = true,
                    pause = state.data.pause.takeIf { holders(state, role).isEmpty() },
                )
            }

            state.step == "night" -> view.copy(
                title = text("Leszállt az éj", "Night falls"),
                info = text("Mindenki a telefonján lép.", "Everyone makes their move on their phone."),
                task = viewer?.let { nightTask(state, it) },
            )

            state.step == "talk" -> view.copy(
                narration = MorningCall.takeIf { state.data.narrated },
                title = text("Felkelt a nap. Ki a vérfarkas?", "The sun is up. Who is the werewolf?"),
                info = text("Ha elég volt, a házigazda indítja a szavazást.", "The host starts the vote."),
                seconds = state.data.seconds,
            )

            else -> view.copy(
                title = text("Kire szavazol?", "Who do you vote for?"),
                task = viewer?.let { voter -> Task.Pick((state.ids - voter).map { same(state.name(it)) }) },
            )
        }
    }

    /** Who is out, saying apart whom a hunter took along, as nobody voted for that one. */
    private fun out(state: TableState<NightData>): LocalizedText {
        val data = state.data
        val shot = data.dead.filter { data.held[it] == NightRole.HUNTER }.mapNotNull { data.votes[it] }.toSet()
        return when {
            data.dead.isEmpty() -> text("Senkit sem szavaztak ki.", "Nobody was voted out.")

            shot.isEmpty() -> text("Kiszavazva: ${state.names(data.dead)}", "Voted out: ${state.names(data.dead)}")

            else -> text(
                "Kiesett: ${state.names(data.dead)}. A Vadász magával vitte: ${state.names(shot)}",
                "Out: ${state.names(data.dead)}. The Hunter took along: ${state.names(shot)}",
            )
        }
    }

    private fun reveal(state: TableState<NightData>): TableView {
        val data = state.data
        val winnerRoles = data.winners.map { data.held.getValue(it) }.toSet()
        val title = when {
            data.winners.isEmpty() -> text("Senki sem nyert!", "Nobody wins!")

            NightRole.TANNER in winnerRoles && winnerRoles.size == 1 -> text("A Bolond nyert!", "The Fool wins!")

            winnerRoles.any { it == NightRole.WOLF || it == NightRole.MINION } ->
                text("A farkasok nyertek!", "The wolves win!")

            else -> text("A falu nyert!", "The village wins!")
        }
        val out = out(state)
        val people = state.ids.map { player ->
            val dealt = data.dealt.getValue(player).title
            val held = data.held.getValue(player).title
            val name = state.name(player)
            val vote = data.votes[player]?.let { " · szavazata: ${state.name(it)}" }.orEmpty()
            val path = { from: String, to: String -> if (from == to) from else "$from – $to" }
            Line(
                text("$name: ${path(dealt.hu, held.hu)}$vote", "$name: ${path(dealt.en, held.en)}$vote"),
                strong = player in data.winners,
            )
        }
        val center = Line(
            text(
                "Középen: ${data.center.joinToString { it.title.hu }}",
                "Centre: ${data.center.joinToString { it.title.en }}",
            ),
        )
        return table(state, title = title, info = out).copy(board = people + center)
    }
}
