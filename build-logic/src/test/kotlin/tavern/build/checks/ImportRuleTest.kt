package tavern.build.checks

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ImportRuleTest {

    @Test
    fun inlineTypesOfTheJdkAndTheGameBreakTheRule() {
        val lines = listOf(
            "var list = new java.util.ArrayList<String>();",
            "io.github.digitalsmile.tavern.rules.state.GameState state = null;",
            "var ok = new ArrayList<String>();",
        )

        assertEquals(listOf(1, 2), ImportRule.violations(lines))
    }

    @Test
    fun importsCommentsAndStringsDoNot() {
        val lines = listOf(
            "package io.github.digitalsmile.tavern.rules;",
            "import java.util.List;",
            "// see java.util.List",
            " * {@link java.util.List}",
            "/* java.util.Map */",
            "var name = \"java.util.List\";",
            "var escaped = \"a \\\" java.util.List\";",
        )

        assertEquals(listOf<Int>(), ImportRule.violations(lines))
    }

    @Test
    fun packagesAndMembersWithoutATypeDoNot() {
        val lines = listOf(
            "var version = java.lang.Runtime.version();",
            "var x = myjava.util.Thing;",
            "var y = other.java.util.List.of();",
        )

        assertEquals(listOf(1), ImportRule.violations(lines))
    }
}
