package cv.render

import cv.dsl.cv
import cv.model.Cv
import cv.model.Organization
import cv.render.latex.LatexRenderer
import cv.render.markdown.MarkdownRenderer
import cv.render.web.WebRenderer
import cv.testing.Lualatex
import cv.testing.compilePdf
import cv.testing.namedCv
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Tags keep their text, and empty tags, locations, lists and sections leave no trace in any format. */
class OptionalFieldsTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `every tag is one chip with unchanged text in the PDF`() {
        val pdf = document.compilePdf(directory)

        pdf.assertContains("C, C++ CI/CD", "1 ... 4", "100% {safe}", "Rust, Go a...z")
    }

    @Test
    fun `the LaTeX sources keep the tags apart`() {
        LatexRenderer.render(document, directory)

        val work = directory.resolve("sections/experience.tex").readText()
        assertContains(work, """tags = {\cvdslItems{{Work chip}{C, C++}{CI/CD}}}""")
        assertContains(work, """tags = {\cvdslItems{{1}{...}{4}{100\% \{safe\}}}}""")
        val projects = directory.resolve("sections/projects.tex").readText()
        assertContains(projects, """tags = {\cvdslItems{{Project chip}{Rust, Go}{a...z}}}""")
    }

    @Test
    fun `an entry without tags reserves no space for them in the PDF`() {
        val pdf = document.compilePdf(directory)

        // The tag row is roughly one line high; the gap after an entry stays the same.
        for (kind in listOf("Work", "Project")) {
            val withTags = pdf.distance("$kind body with tags.", "$kind without tags")
            val withoutTags = pdf.distance("$kind body without tags.", "$kind after")
            val afterTagRow = pdf.distance("$kind chip", "$kind without tags")
            assertTrue(withTags - withoutTags > MINIMUM_LINE, "$kind: $withTags pt with, $withoutTags pt without tags")
            assertTrue(abs(withoutTags - afterTagRow) < TOLERANCE, "$kind: $withoutTags pt, not $afterTagRow pt")
        }
    }

    @Test
    fun `an empty location leaves no separator in the PDF`() {
        val pdf = document.compilePdf(directory)
        pdf.assertContains("Work without tags, Acme 2021", "Degree: School\n")
        assertFalse("Acme," in pdf.text, pdf.text)
        assertFalse("School," in pdf.text, pdf.text)
    }

    @Test
    fun `an empty location leaves no separator in Markdown`() {
        MarkdownRenderer.render(document, directory)
        val markdown = directory.resolve("cv.md").readText()
        assertContains(markdown, "**Acme** · 2021\n")
        assertContains(markdown, "Degree: **School**\n")
    }

    @Test
    fun `an empty location leaves no separator on the web page`() {
        WebRenderer.render(document, directory)
        val html = directory.resolve("index.html").readText()
        assertContains(html, """<div class="work-sub"><strong>Acme</strong></div>""")
        assertContains(html, "Degree: <strong>School</strong></div>")
    }

    @Test
    fun `empty lists and sections change nothing in any format`() {
        fun document(empty: Boolean) = namedCv {
            if (empty) skills("Skills", "faCode") {}
            experience("Experience", "faSuitcase", id = "experience") {
                work("Role", Organization("Acme"), "", "2021") {
                    paragraph("Text.")
                    if (empty) bullets {}
                }
                if (empty) work("Role", Organization("Acme"), "", "2020") { bullets { item("") } }
                else work("Role", Organization("Acme"), "", "2020") {}
            }
            if (empty) objects("Talks", "faMicrophone", id = "talks", type = "talk") {}
        }

        val (filled, withEmptyParts) = listOf(false, true).map { empty ->
            val output = directory.resolve("$empty")
            listOf(LatexRenderer, WebRenderer, MarkdownRenderer).forEach { it.render(document(empty), output) }
            output
        }
        for (file in listOf("cv.tex", "sections/experience.tex", "layout.tsv", "index.html", "cv.md")) {
            assertEquals(filled.resolve(file).readText(), withEmptyParts.resolve(file).readText(), file)
        }
        val sections = withEmptyParts.resolve("sections").listDirectoryEntries().map { it.name }
        assertEquals(listOf("experience.tex"), sections)
        Lualatex.compile(withEmptyParts, "cv.tex")
    }

    private val document: Cv = cv {
        firstName = "Ada"
        lastName = "Lovelace"
        tagline = "Pioneer"
        footerText = "CV"
        experience("Experience", "faSuitcase", id = "experience") {
            work("Work with tags", Organization("Beta"), "London", "2020", listOf("Work chip", "C, C++", "CI/CD")) {
                paragraph("Work body with tags.")
            }
            work("Work without tags", Organization("Acme"), "", "2021") { paragraph("Work body without tags.") }
            work("Work after", Organization("Beta"), "London", "2022", listOf("1", "...", "4", "100% {safe}")) {
                paragraph("Last work body.")
            }
        }
        projects("Projects", "faLaptop") {
            project("Project with tags", Organization("Beta"), "2020", listOf("Project chip", "Rust, Go", "a...z")) {
                paragraph("Project body with tags.")
            }
            project("Project without tags", Organization("Beta"), "2021") {
                bullets { item("Project body without tags.") }
            }
            project("Project after", Organization("Beta"), "2022") { paragraph("Last project body.") }
        }
        education("Education", "faGraduationCap") {
            entry("1830", degree = "Degree", institution = Organization("School"), location = "")
        }
    }

    private companion object {
        const val MINIMUM_LINE = 9f
        const val TOLERANCE = 2f
    }
}
