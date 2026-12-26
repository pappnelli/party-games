package hu.partygames.core.content

import kotlin.test.Test
import kotlin.test.assertEquals

class WithoutTest {
    private fun cards(tag: String, count: Int) =
        (1..count).map { Card("$tag$it", LocalizedText("$tag $it", "$tag $it"), listOf(tag)) }

    @Test
    fun aMarkedCardIsLeftOut() {
        val left = cards("truth", 12).without(setOf("truth 3"))
        assertEquals(11, left.size)
        assertEquals(false, left.any { it.id == "truth3" })
    }

    @Test
    fun aSmallKindStaysWholeWhileTheOthersAreThinned() {
        val all = cards("truth", 12) + cards("dare", 10)
        val left = all.without(setOf("truth 1", "dare 1"))
        assertEquals(11, left.count { "truth" in it.tags })
        assertEquals(10, left.count { "dare" in it.tags })
    }
}
