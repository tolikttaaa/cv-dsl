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
        val sizes = measure(
            "link" to """\cvdslLink{https://example.com}{Link} text""",
            "plain" to "Link text",
        )

        assertEquals(sizes.getValue("plain"), sizes.getValue("link"))
    }

    @Test
    fun `a page mark does not change the spacing`() {
        val sizes = measure(
            "plain" to "A B",
            "mark_after_space" to """A \cvdslMark B""",
            "mark_before_space" to """A\cvdslMark{} B""",
            "column" to """\vbox{\hsize4cm A\par\vskip9pt B}""",
            "column_with_mark" to """\vbox{\hsize4cm A\par\vskip9pt\cvdslMark B}""",
            // The height of this box is the one of its first line.
            "top" to """\vtop{\hsize4cm\parskip3pt A\par B}""",
            "top_with_mark" to """\vtop{\hsize4cm\parskip3pt\cvdslMark A\par B}""",
        )

        assertEquals(sizes.getValue("plain"), sizes.getValue("mark_after_space"))
        assertEquals(sizes.getValue("plain"), sizes.getValue("mark_before_space"))
        assertEquals(sizes.getValue("column"), sizes.getValue("column_with_mark"))
        assertEquals(sizes.getValue("top"), sizes.getValue("top_with_mark"))
    }

    @Test
    fun `text that is kept together does not change the spacing`() {
        val table = """\begin{tabular}{ll}a&b\\\cvdslAllowPageBreak c&d\end{tabular}"""
        val box = """\begin{minipage}{3cm}Many words in a box\par\cvdslAllowPageBreak g\end{minipage}"""
        val list = """\begin{itemize}\item a\par\cvdslAllowPageBreak\item b\end{itemize}"""
        val texts = mapOf("text" to "A\\par\\cvdslAllowPageBreak B", "table" to table, "box" to box, "list" to list)
        fun column(text: String) = """\vbox{\hsize4cm\parskip3pt x\par $text\par x}"""

        val sizes = measure(
            *texts.flatMap { (name, text) ->
                listOf(name to column(text), "${name}_together" to column("\\cvdslKeepTogether{$text}"))
            }.toTypedArray(),
        )

        for (name in texts.keys) assertEquals(sizes.getValue(name), sizes.getValue("${name}_together"), name)
    }

    /**
     * Width and height of each fragment typeset in an `\hbox`, as printed by TeX.
     * The fragments stand in a section, because page marks need one.
     */
    private fun measure(vararg fragments: Pair<String, String>): Map<String, String> {
        LatexTemplate.extractTo(directory)
        directory.resolve("measure.tex").writeText(
            buildString {
                appendLine("""\documentclass[localFont]{cvdsl}""")
                appendLine("""\cvdslSectionLayout{measure}{%""")
                for ((name, fragment) in fragments) {
                    appendLine("""\setbox0\hbox{$fragment}\typeout{SIZE $name=\the\wd0,\the\ht0}%""")
                }
                appendLine("}")
                appendLine("""\begin{document}""")
                appendLine("""\cvdslSection{key}{type = {measure}}{}x""")
                appendLine("""\end{document}""")
            },
        )
        val output = Lualatex.compile(directory, "measure.tex")
        return Regex("""^SIZE (\w+)=(\S+)$""", RegexOption.MULTILINE).findAll(output)
            .associate { it.groupValues[1] to it.groupValues[2] }
    }
}
