package cv.render.latex

import cv.layout.PageMarks
import cv.model.Cv
import cv.model.Organization
import cv.testing.CompiledPdf
import cv.testing.TestTemplate
import cv.testing.compilePdf
import cv.testing.namedCv
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.createDirectory
import kotlin.io.path.readLines
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Page marks name the page of their text, whatever a template looks like. The
 * templates here share nothing with `cvdsl.cls`, and their pages can break
 * between any two lines.
 */
class PageMarkPlacementTest {
    @TempDir
    lateinit var directory: Path

    /**
     * How a template shows the sections and the entries of a CV. An entry starts
     * with the role and ends with the description.
     */
    private data class Layout(val name: String, val section: String, val entry: String, val preamble: String = "") {
        fun template(withMarks: Boolean = true) = TestTemplate(
            name = "marks",
            source = """
                \ProvidesClass{marks}
                \LoadClass{article}
                \RequirePackage[paperheight=14cm, textheight=10cm]{geometry}
                \RequirePackage{multicol, longtable}
                \RequirePackage{cvdsl-base}
                \cvdslTemplate{marks}{1}
                \setlength\parskip{3pt}
                ${if (withMarks) "" else """\RenewDocumentCommand\cvdslMark{}{}"""}
                $preamble
                \cvdslDocumentLayout{\cvdslUseRemainingSections}
                \cvdslSectionLayout{*}{$section}
                \cvdslObjectLayout{work}{$entry}
            """.trimIndent(),
        )
    }

    private val layouts = listOf(
        Layout("paragraphs", "$TITLE\\cvdslObjects\\cvdslMark", """\cvdslMark$ROLE\par$TEXT\par\medskip\cvdslMark"""),
        // An entry starts before the paragraph of the last one ends.
        Layout("headings", "$TITLE\\cvdslObjects\\cvdslMark", """\cvdslMark\subsection*{$ROLE}$TEXT\cvdslMark"""),
        Layout("boxes", "$TITLE\\cvdslObjects\\cvdslMark", """\cvdslMark\hbox{$ROLE}$TEXT\par\cvdslMark"""),
        Layout(
            "columns",
            "$TITLE\\begin{multicols}{2}\\cvdslObjects\\end{multicols}\\cvdslMark",
            """\cvdslMark$ROLE\par$TEXT\par\cvdslMark\bigskip""",
        ),
        Layout(
            "table",
            "$TITLE\\begin{longtable}{p{3cm}p{5cm}}\\cvdslObjects\\multicolumn{2}{l}{End\\cvdslMark}\\end{longtable}",
            """\cvdslMark$ROLE & $TEXT\cvdslMark\\""",
        ),
    )

    @Test
    fun `a mark is on the page of its text`() {
        for (layout in layouts) {
            val pdf = compile(layout)

            val pages = (1..ENTRIES).map { listOf(pdf.pageOf("Role $it."), pdf.pageOf("End $it.")) }
            val sections = listOf(listOf(pdf.pageOf("Jobs"), pages.last().last()))
            assertEquals(sections + pages, listOf("jobs", *entryKeys).map(marks(layout)::getValue), layout.name)
        }
    }

    @Test
    fun `marks do not change the PDF`() {
        for (layout in layouts) {
            assertEquals(compile(layout, withMarks = false).lines, compile(layout).lines, layout.name)
        }
    }

    @Test
    fun `a mark after the last page of a section is on this page`() {
        val layout = layouts.first().copy(section = "$TITLE\\cvdslObjects\\newpage\\cvdslMark")

        val pdf = compile(layout)

        assertEquals(listOf(pdf.pageOf("Jobs"), pdf.pageOf("End $ENTRIES.")), marks(layout)["jobs"])
    }

    @Test
    fun `pages that a template adds at the end are counted`() {
        val layout = layouts.first().copy(preamble = """\AtEndDocument{\newpage Appendix\newpage Index}""")

        val pdf = compile(layout)

        val marks = PageMarks.parse(directory.resolve(layout.name).resolve("cv.pagemarks").readText())
        assertEquals(pdf.pageOf("Index"), marks.pageCount)
    }

    private val entryKeys = Array(ENTRIES) { "jobs/${it + 1}" }

    private fun compile(layout: Layout, withMarks: Boolean = true): CompiledPdf {
        val target = directory.resolve(if (withMarks) layout.name else "${layout.name}-without").createDirectory()
        return cv.compilePdf(target, layout.template(withMarks))
    }

    /** The pages of the marks of each element, in the order of the document. */
    private fun marks(layout: Layout): Map<String, List<Int>> =
        directory.resolve(layout.name).resolve("cv.pagemarks").readLines().map { it.split(" ") }
            .filter { it.first() == "mark" }.groupBy({ it[1] }, { it[2].toInt() })

    private val cv: Cv = namedCv {
        experience("Jobs", "faSuitcase", id = "jobs") {
            for (number in 1..ENTRIES) {
                work("Role $number.", Organization("Acme"), "London", "1843") {
                    // The entries have different heights, so the pages end at different parts of them.
                    paragraph("Some words that fill a line of the page. ".repeat(1 + number % 4))
                    paragraph("End $number.")
                }
            }
        }
    }

    private companion object {
        const val ENTRIES = 40
        const val TITLE = """\section*{\cvdslSectionField{title}}\cvdslMark"""
        const val ROLE = """\textbf{\cvdslField{role}}"""
        const val TEXT = """\cvdslField{description}"""
    }
}
