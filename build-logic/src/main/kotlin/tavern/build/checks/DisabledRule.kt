package tavern.build.checks

/** House rule (ADR 0208): a disabled test names the ADR it waits for, and STATUS.md's "Next" names that ADR. */
object DisabledRule {
    private val adr = Regex("""ADR (\d{4})""")

    /** STATUS.md from its "Next" heading on. */
    fun next(status: String): String = status.substringAfter("\n## Next")

    /** The 1-based numbers of the `@Disabled` lines whose reason names no ADR that [next] names. */
    fun violations(lines: List<String>, next: String): List<Int> =
        lines.withIndex().filter { (_, line) -> line.trim().startsWith("@Disabled") }.mapNotNull { (index, _) ->
            // the reason may run over the next lines
            val reason = lines.subList(index, minOf(lines.size, index + 4)).joinToString(" ")
            val named = adr.findAll(reason).map { it.groupValues[1] }.toList()
            val tracked = named.any { next.contains("ADR $it") || next.contains("adr/$it") }
            if (tracked) null else index + 1
        }
}
