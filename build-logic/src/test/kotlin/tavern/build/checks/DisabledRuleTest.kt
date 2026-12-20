package tavern.build.checks

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DisabledRuleTest {
    private val status = """
        # Status

        ADR 0100 is done.

        ## Next

        0. The refactoring ([ADR 0204](adr/0204-global-refactoring-plan.md)).
        1. Multiplayer (ADR 0197).
    """.trimIndent()

    @Test
    fun nextIsTheStatusFromItsHeadingOn() {
        val next = DisabledRule.next(status)

        assertEquals(false, next.contains("ADR 0100"))
        assertEquals(true, next.contains("ADR 0197"))
    }

    @Test
    fun aDisabledTestNamesAnAdrOfNext() {
        // the reason is read from the annotation's line and the three after it
        val gap = List(3) { "" }
        val lines = listOf("@Disabled(\"waits for ADR 0197\")") + gap +
            listOf("@Disabled(\"waits for ADR 0100, which is done\")") + gap +
            listOf("@Disabled(\"no reason\")") + gap +
            listOf("@Disabled(", "    \"the reason on the next line: ADR 0204\")")

        assertEquals(listOf(5, 9), DisabledRule.violations(lines, DisabledRule.next(status)))
    }
}
