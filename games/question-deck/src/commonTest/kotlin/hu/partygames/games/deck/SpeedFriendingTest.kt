package hu.partygames.games.deck

import kotlin.test.Test
import kotlin.test.assertEquals

class SpeedFriendingTest {
    @Test
    fun everyoneSitsInExactlyOneGroupEveryRound() {
        val game = session(SpeedFriending(cards(10)))
        repeat(3) {
            val seated = game.view.value.groups.flatten().map { it.id }
            assertEquals(players.map { it.id }.toSet(), seated.toSet())
            assertEquals(players.size, seated.size)
            game.send(FriendingAction.Next)
        }
    }
}
