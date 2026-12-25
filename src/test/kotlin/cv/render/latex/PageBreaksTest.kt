package cv.render.latex

import cv.dsl.CvBuilder
import cv.dsl.DescriptionBuilder
import cv.layout.LayoutManifest
import cv.layout.PageMarks
import cv.layout.PdfLayoutReport
import cv.model.Organization
import cv.model.PageFit
import cv.testing.CompiledPdf
import cv.testing.TestTemplate
import cv.testing.compilePdf
import cv.testing.namedCv
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

/** The PDF breaks inside an entry only where the CV allows it, and never loses content at the end of a page. */
class PageBreaksTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `an entry that does not fit continues on the next page at an allowed place`() {
        for ((kind, section) in sections) {
            val pdf = compile("$kind-split") {
                filler()
                section(LINES, true)
            }
            assertEquals(1, pdf.pageOf("Upper ${LINES - 1}."), kind)
            assertEquals(2, pdf.pageOf("Lower 0."), kind)
        }
    }

    @Test
    fun `an entry stays together without an allowed place`() {
        for ((kind, section) in sections) {
            val pdf = compile("$kind-together") {
                filler()
                section(LINES, false)
            }
            assertEquals(2, pdf.pageOf("Upper 0."), kind)
        }
    }

    @Test
    fun `an allowed place that is not needed changes nothing`() {
        val (without, with) = listOf(false, true).map { allowed ->
            compile("same-$allowed") { sections.values.forEach { section -> section(2, allowed) } }
        }
        assertEquals(1, without.lines.last().page)
        assertEquals(without.lines, with.lines)
    }

    @Test
    fun `content that is cut off is named`() {
        val problems = sections.mapValues { (kind, section) ->
            compile("$kind-long") { section(2 * LINES, false) }
            problems("$kind-long")
        }
        // The section moves to a page of its own first.
        fun cutOff(element: String) = listOf("$element does not fit on page 2, so its end is cut off")
        assertEquals(
            mapOf(
                "summary" to cutOff("Title"),
                "work" to cutOff("Title › Role, Acme"),
                "project" to cutOff("Title › Name"),
                "talk" to cutOff("Title › Talk"),
                "bullets" to cutOff("Title › Name"),
                // All rows are one table, so the table is too long and not one of the rows.
                "skills" to cutOff("Title"),
            ),
            problems,
        )
    }

    @Test
    fun `an entry on two pages breaks the rule that it must fit on one`() {
        compile("rule") {
            filler()
            experience("Title", "faUser", id = "work") {
                work("Role", company, "", "2020", pageFit = PageFit.SinglePage) { blocks(LINES, allowed = true) }
            }
        }
        assertEquals(
            listOf("Title › Role, Acme must fit on a single page, but spans pages 1–2"),
            problems("rule"),
        )
    }

    @Test
    fun `other templates can keep text together too`() {
        for ((kind, layout) in boxedLayouts) {
            val template = TestTemplate("boxed", TestTemplate.plain + "\n" + layout)
            val content: CvBuilder.(Boolean) -> Unit = { allowed ->
                summary("Filler", "faUser") { repeat(LINES) { paragraph("Filler $it.") } }
                sections.getValue(kind)(LINES, allowed)
            }
            val split = compile("$kind-split", template) { content(true) }
            assertEquals(listOf(1, 1), listOf("Upper 0.", "Upper ${LINES - 1}.").map(split::pageOf), kind)
            assertEquals(listOf(2, 2), listOf("Lower 0.", "Lower ${LINES - 1}.").map(split::pageOf), kind)
            assertEquals(emptyList(), problems("$kind-split"), kind)

            val together = compile("$kind-together", template) { content(false) }
            assertEquals(2, together.pageOf("Upper 0."), kind)
            assertEquals(emptyList(), problems("$kind-together"), kind)
        }
    }

    @Test
    fun `content that is cut off by another template is named`() {
        val template = TestTemplate("boxed", TestTemplate.plain + "\n" + boxedLayouts.getValue("work"))
        compile("long", template) { sections.getValue("work")(2 * LINES, false) }
        assertEquals(1, problems("long").count { it.startsWith("Title › Role, Acme does not fit on page") })
    }

    private fun compile(name: String, template: TestTemplate? = null, content: CvBuilder.() -> Unit): CompiledPdf =
        namedCv(content).compilePdf(directory.resolve(name), template)

    private fun problems(name: String): List<String> {
        val output = directory.resolve(name)
        return PdfLayoutReport.of(
            manifest = LayoutManifest.parse(output.resolve(LayoutManifest.FILE_NAME).readText()),
            marks = PageMarks.parse(output.resolve("cv.pagemarks").readText()),
            log = output.resolve("cv.tex.output").readText().lineSequence(),
        ).problems
    }

    private companion object {
        /** A page has space for about 55 lines, so two of these blocks and the [filler] do not fit. */
        const val LINES = 18

        val company = Organization("Acme")

        fun CvBuilder.filler() = projects("Filler", "faUser", id = "filler") {
            project("Filler", company, "2020") { repeat(LINES) { paragraph("Filler $it.") } }
        }

        /** Two blocks of lines, with an allowed place between them on demand. */
        fun DescriptionBuilder.blocks(lines: Int, allowed: Boolean) {
            repeat(lines) { paragraph("Upper $it.") }
            if (allowed) allowPageBreak()
            repeat(lines) { paragraph("Lower $it.") }
        }

        /** Layouts that put an entry into a box or a table, which TeX never splits. */
        val boxedLayouts = mapOf(
            "work" to """
                \cvdslObjectLayout{work}{\cvdslKeepTogether{%
                  \begin{minipage}{\linewidth}\cvdslField{role}\cvdslMark\par
                    \cvdslField{description}\cvdslMark\end{minipage}}}
            """,
            "skills" to """
                \cvdslSectionLayout{skills}{\section*{\cvdslSectionField{title}}\cvdslMark\nobreak
                  \cvdslKeepTogether{\begin{tabular}{l|l}\cvdslObjects\end{tabular}}}
                \cvdslObjectLayout{skill}{\cvdslField{category} & \cvdslField{skills}\cvdslMark\\}
            """,
        ).mapValues { it.value.trimIndent() }

        val sections = mapOf<String, CvBuilder.(lines: Int, allowed: Boolean) -> Unit>(
            "summary" to { lines, allowed -> summary("Title", "faUser", id = "summary") { blocks(lines, allowed) } },
            "work" to { lines, allowed ->
                experience("Title", "faUser", id = "work") {
                    work("Role", company, "", "2020", listOf("Tag")) { blocks(lines, allowed) }
                }
            },
            "project" to { lines, allowed ->
                projects("Title", "faUser", id = "project") {
                    project("Name", company, "2020", listOf("Tag")) { blocks(lines, allowed) }
                }
            },
            "talk" to { lines, allowed ->
                objects("Title", "faUser", id = "talk", type = "talk") {
                    item { field("title", "Talk"); description { blocks(lines, allowed) } }
                }
            },
            "bullets" to { lines, allowed ->
                projects("Title", "faUser", id = "bullets") {
                    project("Name", company, "2020") {
                        bullets {
                            repeat(lines) { item("Upper $it.") }
                            if (allowed) allowPageBreak()
                            repeat(lines) { item("Lower $it.") }
                        }
                    }
                }
            },
            "skills" to { lines, allowed ->
                skills("Title", "faUser", id = "skills") {
                    repeat(lines) { entry("Row", listOf("Upper $it.")) }
                    if (allowed) allowPageBreak()
                    repeat(lines) { entry("Row", listOf("Lower $it.")) }
                }
            },
        )
    }
}
