package hu.partygames.games.online

import hu.partygames.core.engine.LocalGameSession
import hu.partygames.core.model.Language
import hu.partygames.core.model.PartyProfile
import hu.partygames.core.model.Player
import hu.partygames.core.model.PlayerId
import hu.partygames.games.online.table.DuelCard
import hu.partygames.games.online.table.DuelHero
import hu.partygames.games.online.table.DuelKind
import hu.partygames.games.online.table.DuelNet
import hu.partygames.games.online.table.DuelRole
import hu.partygames.games.online.table.Fighter
import hu.partygames.games.online.table.TableAction
import hu.partygames.games.online.table.TableView
import hu.partygames.games.online.table.Task
import hu.partygames.games.online.table.distance
import hu.partygames.games.online.table.duelRoles
import hu.partygames.games.online.table.winners
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DuelTest {
    private fun players(count: Int) = (1..count).map { Player(PlayerId("p$it"), "P$it", Language.EN) }

    private fun fighter(role: DuelRole, life: Int = 4, hero: DuelHero = DuelHero.MEDIC) = Fighter(role, hero, life)

    @Test
    fun everyTableHasOneCaptainAndARoleForEverybody() {
        (4..8).forEach { count ->
            val roles = duelRoles(count)
            assertEquals(count, roles.size)
            assertEquals(1, roles.count { it == DuelRole.CAPTAIN })
            assertTrue(roles.count { it == DuelRole.OUTLAW } >= 2)
        }
    }

    @Test
    fun seatsAreCountedTheShorterWayAmongThoseStanding() {
        val order = players(5).map { it.id }
        val table = order.associateWith { fighter(DuelRole.OUTLAW) }
        assertEquals(2, table.distance(order, order[0], order[3]))
        val fallen = table + (order[4] to fighter(DuelRole.OUTLAW, life = 0))
        assertEquals(1, fallen.distance(order, order[0], order[3]))
        val shadow = table + (order[1] to fighter(DuelRole.OUTLAW, hero = DuelHero.SHADOW))
        assertEquals(2, shadow.distance(order, order[0], order[1]))
    }

    @Test
    fun whoeverIsLeftDecidesTheWinner() {
        val ids = players(3).map { it.id }
        fun table(vararg roles: Pair<DuelRole, Int>) =
            roles.mapIndexed { index, (role, life) -> ids[index] to fighter(role, life) }.toMap()
        assertEquals(
            setOf(DuelRole.OUTLAW),
            table(DuelRole.CAPTAIN to 0, DuelRole.OUTLAW to 1, DuelRole.LONER to 1).winners(),
        )
        assertEquals(
            setOf(DuelRole.LONER),
            table(DuelRole.CAPTAIN to 0, DuelRole.OUTLAW to 0, DuelRole.LONER to 1).winners(),
        )
        assertEquals(
            setOf(DuelRole.CAPTAIN, DuelRole.GUARD),
            table(DuelRole.CAPTAIN to 1, DuelRole.OUTLAW to 0, DuelRole.LONER to 0).winners(),
        )
    }

    @Test
    fun sidesStayHiddenAndOnlyTheCaptainIsShown() {
        val game = LocalGameSession(DuelNet(), players(5), PartyProfile(), seed = 7)
        val shared = game.view.value
        assertTrue(shared.secret.isEmpty() && shared.hand.isEmpty() && shared.help.isEmpty())
        val sides = shared.board.count { line -> DuelRole.entries.any { it.label.en in line.notes.single().en } }
        assertEquals(1, sides)
        assertTrue(players(5).all { game.viewFor(it.id).secret.isNotEmpty() })
    }

    /** Random but legal play must always come to an end. */
    @Test
    fun gamesOfEverySizeComeToAnEnd() {
        (4..8).flatMap { count -> (1..20).map { count to it } }.forEach { (count, seed) -> playOut(count, seed) }
    }

    private fun playOut(count: Int, seed: Int) {
        val random = Random(seed)
        val game = LocalGameSession(DuelNet(), players(count), PartyProfile(), seed = seed.toLong())
        var steps = 0
        while (!game.view.value.finished && steps++ < STEPS) {
            val view = game.view.value
            if (view.resting) {
                game.send(TableAction.Next)
            } else {
                val player = view.expected.first { it !in view.done }
                game.send(TableAction.Send(player, listOf(reply(game.viewFor(player), random))))
            }
        }
        assertTrue(game.view.value.finished, "$count players, seed $seed did not finish")
        assertTrue(game.view.value.scores.values.any { it > 0 })
    }

    private fun reply(own: TableView, random: Random): String {
        val moves = own.hand.mapNotNull { it.move }
        return when (val task = own.task) {
            is Task.Pick -> "${random.nextInt(task.options.size)}"

            is Task.Play -> {
                val pass = "a0".takeIf { task.actions.isNotEmpty() }
                val play = moves.isNotEmpty() && (pass == null || random.nextInt(PASS_ONE_IN) > 0)
                if (play) moves.random(random) else pass!!
            }

            else -> error("unexpected task $task")
        }
    }

    @Test
    fun cardsHaveDistinctIds() {
        val ids = hu.partygames.games.online.table.duelDeck().map(DuelCard::id)
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(DuelKind.entries.all { it.copies > 0 })
    }

    private companion object {
        const val STEPS = 5000
        const val PASS_ONE_IN = 4
    }
}
