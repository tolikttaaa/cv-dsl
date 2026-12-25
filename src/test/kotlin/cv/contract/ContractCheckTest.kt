package cv.contract

import cv.contract.check.ContractCheck
import cv.contract.check.ContractSamples
import cv.render.CvRenderer
import cv.render.latex.LatexRenderer
import cv.render.markdown.MarkdownLayouts
import cv.render.markdown.MarkdownRenderer
import cv.render.web.WebRenderer
import cv.testing.compilePdf
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The same samples check every output format. */
class ContractCheckTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `Markdown implements the contract`() {
        val layouts = MarkdownLayouts.objects
        assertEquals(emptyList(), problems(layouts.template, layouts.types, MarkdownRenderer))
    }

    // LaTeX and HTML still read the model instead of the contract. Until they
    // have layouts of their own, only their output is checked.
    @Test
    fun `the web page and the LaTeX sources can show the samples`() {
        assertEquals(emptyList(), problems("web", CvContract.objectTypes.toSet(), WebRenderer))
        assertEquals(emptyList(), problems("latex", CvContract.objectTypes.toSet(), LatexRenderer))
    }

    @Test
    fun `the PDF can show the complete sample`() {
        val pdf = ContractSamples.complete.compilePdf(directory)

        pdf.assertContains("Mathematician", "Charles Babbage", "charles@example.com", "+44 20 0000 0001")
        pdf.assertContains("t.me/charles_babbage", "linkedin.com/in/charles-babbage", "leetcode.com/u/charles")
        pdf.assertContains("github.com/charles")
    }

    @Test
    fun `the web page shows nothing for the missing values of a referee`() {
        WebRenderer.render(ContractSamples.minimal, directory)
        val details = directory.resolve("index.html").readText().substringAfter("""<div class="ref-detail">""")
        assertEquals("", details.substringBefore("</div>").trim())
    }

    @Test
    fun `the web page and Markdown show the contacts of a referee`() {
        WebRenderer.render(ContractSamples.complete, directory)
        val page = directory.resolve("index.html").readText()
        assertContains(page, """<div><a href="mailto:charles@example.com">charles@example.com</a></div>""")
        assertContains(page, "<div>+44 20 0000 0001</div>")
        assertContains(page, """href="https://t.me/charles_babbage" target="_blank" rel="noopener">t.me/charles""")

        MarkdownRenderer.render(ContractSamples.complete, directory)
        assertContains(
            directory.resolve("cv.md").readText(),
            "[charles@example.com](mailto:charles@example.com) · +44 20 0000 0001 · " +
                "[t.me/charles\\_babbage](https://t.me/charles_babbage)",
        )
    }

    @Test
    fun `the PDF can show the minimal sample`() {
        ContractSamples.minimal.compilePdf(directory).assertContains("Mathematician", "Charles Babbage")
    }

    @Test
    fun `missing layouts are reported by name`() {
        val layouts = CvContract.objectTypes.toSet() - RefereeType - SkillType
        assertEquals(
            listOf(
                "Template \"sidebar\" has no layout for \"skill\"",
                "Template \"sidebar\" has no layout for \"referee\"",
            ),
            ContractCheck.problems("sidebar", layouts) { error("must not run") },
        )
    }

    @Test
    fun `a template that needs an optional field is reported with the sample`() {
        val problems = ContractCheck.problems("sidebar", CvContract.objectTypes.toSet()) {
            check(it.tagline.isNotEmpty()) { "The tagline is missing" }
        }
        assertEquals(
            listOf("Template \"sidebar\" cannot show the minimal sample CV: The tagline is missing"),
            problems,
        )
    }

    @Test
    fun `rendering an object without a layout fails with its type`() {
        val skill = ContractObject.of(SkillType, "Entry") {
            it[SkillType.category] = "Technical"
            it[SkillType.skills] = listOf("Algorithms")
        }
        val error = assertFailsWith<IllegalStateException> { ObjectLayouts("sidebar", emptyMap()).render(skill) }
        assertEquals("Template \"sidebar\" has no layout for \"skill\"", error.message)
    }

    @Test
    fun `missing optional fields leave no trace in Markdown`() {
        MarkdownRenderer.render(ContractSamples.minimal, directory)

        assertEquals(
            """
            # Ada Lovelace

            London, UK

            ## Summary

            Mathematician.

            ## Experience

            ### Mathematician
            **Analytical Engines** · 1842

            ## Skills

            | Category | Skills |
            | --- | --- |
            | Technical | Algorithms |

            ## Projects

            ### Note G

            ## Education

            - **1835** — Advanced mathematics

            ## References

            ### Charles Babbage

            """.trimIndent(),
            directory.resolve("cv.md").readText(),
        )
    }

    private fun problems(template: String, layouts: Set<ObjectType>, renderer: CvRenderer) =
        ContractCheck.problems(template, layouts) { renderer.render(it, directory.resolve(template)) }
}
