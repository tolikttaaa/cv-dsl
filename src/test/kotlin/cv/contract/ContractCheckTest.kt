package cv.contract

import cv.contract.check.ContractCheck
import cv.contract.check.ContractSamples
import cv.model.RenderTarget
import cv.render.markdown.MarkdownLayouts
import cv.render.markdown.MarkdownRenderer
import cv.render.web.WebRenderer
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The check itself, and Markdown. `HtmlContractTest` and `LatexContractTest` check the other formats. */
class ContractCheckTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `Markdown implements the contract`() {
        val layouts = MarkdownLayouts.objects
        val problems = ContractCheck.problems(layouts.template, layouts.types) {
            MarkdownRenderer.render(it, directory)
        }
        assertEquals(emptyList(), problems)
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
    fun `Markdown shows the fields and types that a CV adds`() {
        MarkdownRenderer.render(ContractSamples.complete, directory)
        val markdown = directory.resolve("cv.md").readText()

        assertContains(markdown, "- Added notes to it.\n\nTeam size: 2 · Budget: 100% {private}\n\n`Algorithms`")
        assertContains(markdown, "| Technical | Algorithms, Bernoulli numbers · Level: Expert |\n")
        assertContains(markdown, "A method for Bernoulli numbers.\n\nPages: 66\n\n`Research`")
        assertContains(markdown, "London · Tutor: Augustus De Morgan\n")
        assertContains(markdown, "1833 – 1852 · Relation: Co-author\n")
        assertContains(
            markdown,
            """
            ## Talks

            ### [Notes on the Engine & more](https://example.com/talk_1#notes)
            [Royal Society](https://example.com/society) · June 1843

            How a machine could write music.

            - With a demonstration.

            Room: Main hall · Audience: **300** people

            `Music` · `Cards, punched`
            """.trimIndent(),
        )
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

        val talks = ContractSamples.minimal.toDocument(RenderTarget.MARKDOWN).sections.last().objects
        val own = assertFailsWith<IllegalStateException> { ObjectLayouts("sidebar", emptyMap()).render(talks.first()) }
        assertEquals("Template \"sidebar\" has no layout for \"talk\" or \"item\"", own.message)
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

            ## Talks

            ### First talk

            """.trimIndent(),
            directory.resolve("cv.md").readText(),
        )
    }
}
