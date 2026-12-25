package cv.gradle

import cv.model.Cv
import cv.model.Organization
import cv.model.PageFit
import cv.render.latex.LatexRenderer
import cv.testing.Lualatex
import cv.testing.TestTemplate
import cv.testing.assertReportRow
import cv.testing.namedCv
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import org.gradle.api.GradleException
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.io.TempDir

/**
 * Compiles a generated document with the real LuaLaTeX and verifies that the
 * page marks of the template report where elements landed. See [Lualatex] for
 * when it is skipped.
 */
class LualatexLayoutIntegrationTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `page marks of the compiled PDF drive the layout verification`() {
        val (message, report) = compile(longCv())

        assertTrue(message.contains("Experience must fit on a single page, but spans pages 1–2"), message)
        assertReportRow(report, "page 1", "on page 1", "Summary")
        assertReportRow(report, "pages 1–2", "single page", "Experience", violated = true)
        assertReportRow(report, "page 1", "-", "Experience › Role 1, Company 1")
        assertReportRow(report, "page 2", "-", "Experience › Role 12, Company 12")
        assertReportRow(report, "page 2", "on page 2", "Skills")
    }

    @Test
    fun `page rules work with any template that records page marks`() {
        val (message, report) = compile(longCv(entries = 24), TestTemplate.sidebar)

        assertTrue(message.contains("The PDF has 3 pages, but is limited to 2"), message)
        assertTrue(message.contains("Experience must fit on a single page, but spans pages 1–3"), message)
        // The template shows the skills next to the first page, and its entries can be split.
        assertReportRow(report, "page 1", "on page 2", "Skills", violated = true)
        assertReportRow(report, "page 1", "-", "Experience › Role 1, Company 1")
        assertReportRow(report, "pages 1–2", "-", "Experience › Role 8, Company 8")
        assertReportRow(report, "page 3", "-", "Experience › Role 24, Company 24")
    }

    @Test
    fun `an error of the template is the reason of the failure`() {
        val template = TestTemplate("broken", TestTemplate.documentedExample)

        val (message, _) = compile(longCv(), template)

        assertContains(message, "Package cvdsl-base Error: Template \"plain\" has no layout for \"summary\". See ")
    }

    /** Compiles [cv] with the Gradle task. Returns the message of the expected failure and the layout report. */
    private fun compile(cv: Cv, template: TestTemplate? = null): Pair<String, String> {
        val project = ProjectBuilder.builder().withProjectDir(directory.toFile()).build()
        val latex = project.layout.buildDirectory.dir("latex").get().asFile
        LatexRenderer.render(cv, latex.toPath())
        template?.applyTo(latex.toPath())
        val task = project.tasks.register("compileTest", CompileCvPdfTask::class.java).get().apply {
            lualatexExecutable.set(Lualatex.executable())
            latexDirectory.set(latex)
            pdfFile.set(project.layout.buildDirectory.file("cv.pdf"))
            logFile.set(project.layout.buildDirectory.file("lualatex.log"))
            layoutReportFile.set(project.layout.buildDirectory.file("cv-layout.txt"))
        }

        val error = assertFailsWith<GradleException> { task.compile() }

        val report = task.layoutReportFile.get().asFile
        return error.message.orEmpty() to if (report.isFile) report.readText() else ""
    }

    /** Long enough for Experience to spill onto the next page, which breaks its single-page rule. */
    private fun longCv(entries: Int = 12) = namedCv {
        tagline = "Pioneer"
        footerText = "Ada Lovelace — CV"
        pdf {
            fontSize = 9.5
            maxPages = 2
        }
        summary("Summary", "faUser", pageFit = PageFit.OnPage(1)) {
            paragraph("Mathematician and writer.")
        }
        experience("Experience", "faSuitcase", id = "experience", pageFit = PageFit.SinglePage) {
            (1..entries).forEach { index ->
                work("Role $index", Organization("Company $index"), "London", "18$index", listOf("Tag $index")) {
                    paragraph("A position description that is long enough to take a couple of lines. ".repeat(4))
                    bullets { item("An achievement.") }
                }
            }
        }
        skills("Skills", "faCode", pageFit = PageFit.OnPage(2)) {
            entry("Technical", listOf("Algorithms", "Mathematics"))
        }
    }
}
