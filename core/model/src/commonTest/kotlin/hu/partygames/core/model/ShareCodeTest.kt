package hu.partygames.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShareCodeTest {
    private fun pack(cards: Int) = OwnPack(
        id = "a",
        name = "Belső poénok – őrült",
        deck = "never-have-i-ever",
        cards = List(cards) { OwnCard("Én még soha nem ettem $it gombócot.") },
    )

    @Test
    fun aShortShareIsOneCode() {
        val shared = Shared(rules = RuleBundle("Peti-féle", "kings-cup", mapOf("a" to 1), mapOf("q" to "Rímelj!")))
        val code = ShareCode.codes(shared).single()
        assertEquals(Scanned.Done(shared), ShareCollector().add(code))
    }

    @Test
    fun aLongShareIsPutTogetherInAnyOrder() {
        val shared = Shared(pack = pack(60))
        val codes = ShareCode.codes(shared)
        assertTrue(codes.size > 2)
        val collector = ShareCollector()
        codes.drop(1).reversed().forEach { assertIs<Scanned.More>(collector.add(it)) }
        // The same piece twice changes nothing.
        assertIs<Scanned.More>(collector.add(codes.last()))
        assertEquals(Scanned.Done(shared), collector.add(codes.first()))
    }

    @Test
    fun theTextFormSurvivesLineBreaks() {
        val shared = Shared(pack = pack(30))
        val sent = ShareCode.text(shared).chunked(50).joinToString("\n", prefix = " ")
        assertEquals(shared, ShareCode.read(sent))
    }

    @Test
    fun strangeTextIsRefused() {
        val collector = ShareCollector()
        listOf("", "hello", "https://example.com", "PG1.!!!", "PG1.e30", "PGM.x.9.2.abc").forEach {
            assertEquals(Scanned.Unknown, collector.add(it), it)
        }
        assertNull(ShareCode.read(ShareCode.text(Shared(pack = pack(3))).dropLast(5)))
    }

    @Test
    fun onlySoMuchIsSentToAServer() {
        val sent = List(12) { pack(100) }.forSending()
        assertEquals(10, sent.size)
        assertEquals(600, sent.sumOf { it.cards.size })
    }

    @Test
    fun aLinkCarriesTheWholeShare() {
        val shared = Shared(pack = OwnPack("p", "Péntek", "most-likely", listOf(OwnCard("ő", en = "they"))))
        val link = ShareCode.link(shared, "example.org")
        assertTrue(link.startsWith("https://example.org/share#share=PG1."))
        assertEquals(shared, ShareCode.read(ShareCode.fromLink(link)))
        assertEquals(shared, ShareCode.read(ShareCode.fromLink(ShareCode.appLink(link))))
        assertEquals(Scanned.Done(shared), ShareCollector().add("  $link\n"))
        assertEquals(Scanned.Unknown, ShareCollector().add("https://example.org/#share=nonsense"))
    }
}
