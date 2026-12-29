package hu.partygames.games.online

import hu.partygames.games.online.table.ProfileQuestions
import hu.partygames.games.online.table.questionsOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AboutTest {
    @Test
    fun everyQuestionCanBeAskedAboutSomebodyElse() {
        assertEquals(ProfileQuestions.size, ProfileQuestions.map { it.key }.toSet().size)
        ProfileQuestions.forEach {
            assertTrue("{name}" in it.about.hu && "{name}" in it.about.en, it.key)
            val claim = it.claim ?: return@forEach
            assertTrue("{answer}" in claim.hu && "{answer}" in claim.en, it.key)
        }
    }

    @Test
    fun everyPhoneGetsTheSameFourAndNoneIsTooBold() {
        for (spice in 0..3) {
            val asked = (1L..200L).map { questionsOf(it, spice) }
            assertTrue(asked.all { four -> four.toSet().size == 4 && four.all { it.spice <= spice } })
            assertEquals(asked[4], questionsOf(5, spice))
            // Over the year all the questions of that boldness come up.
            assertTrue(asked.flatten().any { it.spice == spice })
        }
    }

    @Test
    fun theAnswersBecomeCards() {
        val answers = listOf(mapOf("overrated" to "sushi", "uniform" to "pilóta", "job" to " "))
        val pointing = aboutCards("most-likely", answers, spice = 1)
        assertEquals(1, pointing.size)
        assertTrue("„sushi”" in pointing.single().text.hu)
        assertEquals(2, aboutCards("provocateur", answers, spice = 3).size)
    }
}
