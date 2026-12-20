package tavern.build.checks

/**
 * House rule: types are imported, never written fully qualified inline in code. A line breaks it when, outside
 * imports, the package line, comments and string literals, it names a class of the JDK or of the game by its
 * package.
 */
object ImportRule {
    private val inline = Regex("""(?<![\w.])(java|javax|jdk|io\.github\.digitalsmile)\.([a-z_][a-z0-9_]*\.)*[A-Z]\w*""")
    private val literal = Regex("\"([^\"\\\\]|\\\\.)*\"")

    /** The 1-based numbers of the lines that name a type inline. */
    fun violations(lines: List<String>): List<Int> =
        lines.withIndex().filter { (_, line) -> breaks(line.trim()) }.map { (index, _) -> index + 1 }

    private fun breaks(code: String): Boolean =
        !code.startsWith("import ") && !code.startsWith("package ") &&
            !code.startsWith("//") && !code.startsWith("*") && !code.startsWith("/*") &&
            inline.containsMatchIn(code.replace(literal, "\"\""))
}
