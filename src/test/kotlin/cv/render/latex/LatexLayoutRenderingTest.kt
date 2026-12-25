package cv.render.latex

import cv.contract.toDocument
import cv.dsl.CvBuilder
import cv.layout.LayoutManifest
import cv.model.Cv
import cv.model.Organization
import cv.model.PageFit
import cv.model.RenderScope
import cv.model.RenderTarget
import cv.testing.namedCv
import cv.testing.sampleCv
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

class LatexLayoutRenderingTest {
    @TempDir
    lateinit var output: Path

    @Test
    fun `passes the print settings that are configured`() {
        assertEquals(listOf("photoSize = {2.2cm},", "hyphenation = {false},"), settings(sampleCv))

        val text: CvBuilder.() -> Unit = { summary("S", "faUser") { paragraph("t") } }
        assertEquals(emptyList(), settings(namedCv(text)))
        assertEquals(listOf("fontSize = {9.5pt},"), settings(namedCv { pdf { fontSize = 9.5 }; text() }))
        assertEquals(listOf("fontSize = {9pt},"), settings(namedCv { pdf { fontSize = 9.0 }; text() }))
    }

    @Test
    fun `every section and entry has its layout key`() {
        val latex = render(sampleCv)

        val objects = Regex("""\\cvdslObject\{(.+?)}\{(.+?)}""")
        assertEquals(
            listOf(
                "summary/1" to "summary", "experience/1" to "work", "skills/1" to "skill", "projects/1" to "project",
                "education/1" to "education", "education/2" to "education", "references/1" to "referee",
            ),
            sampleCv.sections.flatMap { section ->
                val source = latex.resolve("sections/${section.id}.tex").readText()
                assertTrue(source.startsWith("\\cvdslSection{${section.id}}{\n  id = {${section.id}},\n"), source)
                objects.findAll(source).map { it.groupValues[1] to it.groupValues[2] }
            },
        )
        val layout = LayoutManifest.of(sampleCv.toDocument(RenderTarget.PDF), maxPages = null)
        assertEquals(layout, LayoutManifest.parse(latex.resolve("layout.tsv").readText()))
    }

    @Test
    fun `numbers entries after removing those hidden from the PDF`() {
        val scoped = namedCv {
            pdf { maxPages = 2 }
            experience("Experience", "faSuitcase", id = "experience", pageFit = PageFit.OnPage(1)) {
                work("Web only", Organization("A"), "City", "2020", listOf("Tag"), RenderScope.only(RenderTarget.WEB)) {
                    paragraph("hidden")
                }
                work("Printed", Organization("B"), "City", "2021", listOf("Tag"), pageFit = PageFit.SinglePage) {
                    paragraph("shown")
                }
            }
        }
        val latex = render(scoped)

        val experience = latex.resolve("sections/experience.tex").readText()
        assertTrue(experience.contains("\\cvdslObject{experience/1}{work}{\n    role = {Printed},\n"), experience)
        assertFalse(experience.contains("Web only"))
        assertEquals(
            listOf("experience" to PageFit.OnPage(1), "experience/1" to PageFit.SinglePage),
            LayoutManifest.parse(latex.resolve("layout.tsv").readText()).elements.map { it.key to it.pageFit },
        )
    }

    @Test
    fun `the sources name only the types that the PDF shows`() {
        val latex = render(
            namedCv {
                val types = listOf("talk" to RenderScope.all, "jobSearch" to RenderScope.only(RenderTarget.WEB))
                for ((type, scope) in types) {
                    objects("Title", "faCode", id = type, type = type, scope = scope) { item { field("title", "A") } }
                }
            },
        )
        val document = latex.resolve("cv.tex").readText()
        assertTrue("\\cvdslOwnTypes{talk}\n" in document, document)
        assertFalse("jobSearch" in document, document)
    }

    @Test
    fun `rejects page rules beyond the page limit before writing sources`() {
        val impossible = namedCv {
            pdf { maxPages = 1 }
            summary("Summary", "faUser", pageFit = PageFit.OnPage(2)) { paragraph("text") }
        }
        val error = assertFailsWith<IllegalArgumentException> { render(impossible, "impossible") }
        assertEquals("Summary must be on page 2, but the PDF is limited to 1 page", error.message)
        assertFalse(output.resolve("impossible").toFile().exists())
    }

    private fun settings(document: Cv): List<String> = render(document).resolve("cv.tex").readText()
        .substringAfter("\\cvdslSettings{\n").substringBefore("}\n\\")
        .lines().filter { it.isNotEmpty() }.map(String::trim)

    private fun render(document: Cv, name: String = "latex"): Path =
        output.resolve(name).also { LatexRenderer.render(document, it) }
}
