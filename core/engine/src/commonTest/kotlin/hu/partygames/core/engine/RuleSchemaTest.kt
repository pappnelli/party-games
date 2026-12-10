package hu.partygames.core.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RuleSchemaTest {
    private val schema = RuleSchema(
        listOf(
            RuleSetting.Toggle("story", enabledByDefault = true),
            RuleSetting.Choice("rounds", options = listOf(10, 20), default = 20),
        ),
    )

    @Test
    fun missingAndInvalidValuesFallBackToDefaults() {
        val rules = schema.resolve(mapOf("rounds" to 999, "unknown" to 1))
        assertEquals(20, rules.number("rounds"))
        assertTrue(rules.flag("story"))
    }

    @Test
    fun validOverridesWin() {
        val rules = schema.resolve(mapOf("rounds" to 10, "story" to 0))
        assertEquals(10, rules.number("rounds"))
        assertEquals(false, rules.flag("story"))
    }
}
