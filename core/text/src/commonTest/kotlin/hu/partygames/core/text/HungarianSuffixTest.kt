package hu.partygames.core.text

import kotlin.test.Test
import kotlin.test.assertEquals

class HungarianSuffixTest {
    @Test
    fun dativeFollowsVowelHarmony() {
        val expected = mapOf(
            "Anna" to "Annának",
            "Péter" to "Péternek",
            "Bence" to "Bencének",
            "Zsófi" to "Zsófinak",
            "Peti" to "Petinek",
            "Dávid" to "Dávidnak",
        )
        expected.forEach { (name, dative) -> assertEquals(dative, HungarianSuffix.dative(name)) }
    }

    @Test
    fun instrumentalAssimilatesTheFinalConsonant() {
        val expected = mapOf(
            "Anna" to "Annával",
            "Péter" to "Péterrel",
            "Zsolt" to "Zsolttal",
            "Balázs" to "Balázzsal",
            "Anett" to "Anettel",
            "Zsófi" to "Zsófival",
        )
        expected.forEach { (name, result) -> assertEquals(result, HungarianSuffix.instrumental(name)) }
    }

    @Test
    fun templateAddsSuffixesOnlyInHungarian() {
        val names = listOf("Anna", "Péter")
        assertEquals(
            "Mesélj Annának Péterrel!",
            NameTemplate.render("Mesélj {1:dat} {2:inst}!", names, hungarian = true),
        )
        assertEquals("Tell Anna", NameTemplate.render("Tell {1:dat}", names, hungarian = false))
    }
}
