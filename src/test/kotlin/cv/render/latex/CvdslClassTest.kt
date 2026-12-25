package cv.render.latex

import cv.testing.Lualatex
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Typesets fragments with the bundled `cvdsl.cls` and the real LuaLaTeX.
 * See [Lualatex] for when it is skipped.
 */
class CvdslClassTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `a link keeps the space that follows it`() {
        val widths = measure(
            "link" to """\link{https://example.com}{Link} text""",
            "plain" to "Link text",
        )

        assertEquals(widths.getValue("plain"), widths.getValue("link"))
    }

    /** Widths of each fragment typeset in an `\hbox`, as printed by TeX. */
    private fun measure(vararg fragments: Pair<String, String>): Map<String, String> {
        LatexTemplate.extractTo(directory)
        directory.resolve("measure.tex").writeText(
            buildString {
                appendLine("""\documentclass[localFont]{cvdsl}""")
                appendLine("""\begin{document}""")
                for ((name, fragment) in fragments) {
                    appendLine("""\setbox0\hbox{$fragment}\typeout{WIDTH $name=\the\wd0}""")
                }
                appendLine("""x""")
                appendLine("""\end{document}""")
            },
        )
        val output = Lualatex.compile(directory, "measure.tex")
        return Regex("""^WIDTH (\w+)=(\S+)$""", RegexOption.MULTILINE).findAll(output)
            .associate { it.groupValues[1] to it.groupValues[2] }
    }
}
