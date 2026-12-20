package tavern.build.checks

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class AdrIndexTest {

    @Test
    fun aRowPerAdrWithTheLaterAdrsThatChangeIt(@TempDir dir: File) {
        dir.resolve("0001-first.md").writeText("# ADR 0001 — The first | one\n\nStatus: Accepted (2026-10-01).\n")
        dir.resolve("0002-second.md").writeText("# ADR 0002 — The second\n\nStatus: Accepted (2026-10-02). Amends ADR 0001.\n")
        dir.resolve("0003-third.md").writeText("# ADR 0003 — The third\n\nStatus: Proposed. Supersedes nothing yet: ADR 0002.\n")
        dir.resolve("README.md").writeText("not an ADR")

        val rows = AdrIndex.make(dir).lines().filter { it.startsWith("| [") }

        assertEquals(listOf(
            "| [0001](0001-first.md) | The first \\| one | Accepted (2026-10-01); changed by [0002](0002-second.md) |",
            "| [0002](0002-second.md) | The second | Accepted (2026-10-02) |",
            "| [0003](0003-third.md) | The third | Proposed |",
        ), rows)
    }

    @Test
    fun theIndexIsHeadedAndEndsWithANewline(@TempDir dir: File) {
        dir.resolve("0001-first.md").writeText("# ADR 0001 — The first\n\nStatus: Accepted (2026-10-01).\n")

        val index = AdrIndex.make(dir)

        assertTrue(index.startsWith("# Architecture decision records\n"))
        assertTrue(index.endsWith(" |\n"))
    }
}
