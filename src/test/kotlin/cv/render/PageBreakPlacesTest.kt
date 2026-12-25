package cv.render

import cv.contract.FieldKind
import cv.dsl.DescriptionBuilder
import cv.model.Bullets
import cv.model.Cv
import cv.model.Organization
import cv.model.RenderScope
import cv.model.RenderTarget
import cv.render.latex.LatexRenderer
import cv.render.markdown.MarkdownRenderer
import cv.render.web.WebRenderer
import cv.testing.namedCv
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

/** `allowPageBreak()` marks places between the parts that the PDF shows, and does nothing in other formats. */
class PageBreakPlacesTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `places count only the parts that are left`() {
        val description = DescriptionBuilder().apply {
            allowPageBreak()
            paragraph("First")
            paragraph("")
            allowPageBreak()
            allowPageBreak()
            bullets {
                allowPageBreak()
                item("a")
                item("")
                allowPageBreak()
                item("b")
                allowPageBreak()
            }
            allowPageBreak()
            bullets { item("") }
        }.build()

        val shown = FieldKind.Blocks.normalize(description)
        assertEquals(2, shown.blocks.size)
        assertEquals(setOf(1), shown.pageBreaks)
        assertEquals(setOf(1), (shown.blocks.last() as Bullets).pageBreaks)
    }

    @Test
    fun `a place next to a hidden row stays between the rows that are shown`() {
        val webOnly = RenderScope.only(RenderTarget.WEB)
        val cv = namedCv {
            skills("Skills", "faCode") {
                entry("One", listOf("a"))
                allowPageBreak()
                entry("Two", listOf("b"), scope = webOnly)
                entry("Three", listOf("c"))
                entry("Four", listOf("d"))
                allowPageBreak()
                entry("Five", listOf("e"), scope = webOnly)
            }
        }
        LatexRenderer.render(cv, directory)

        val rows = directory.resolve("sections/skills.tex").readText().lines().map { it.trim() }
            .filter { it.startsWith("category") || it == """\cvdslAllowPageBreak""" }
        val allowed = """\cvdslAllowPageBreak"""
        assertEquals(listOf("category = {One},", allowed, "category = {Three},", "category = {Four},"), rows)
    }

    @Test
    fun `other formats do not change`() {
        val (without, with) = listOf(false, true).map { allowed ->
            directory.resolve("$allowed").also { output ->
                listOf(WebRenderer, MarkdownRenderer).forEach { it.render(document(allowed), output) }
            }
        }
        for (file in listOf("index.html", "cv.md")) {
            assertEquals(without.resolve(file).readText(), with.resolve(file).readText(), file)
        }
    }

    private fun document(allowed: Boolean): Cv = namedCv {
        experience("Experience", "faSuitcase", id = "experience") {
            work("Role", Organization("Acme"), "", "2021") {
                paragraph("Text.")
                if (allowed) allowPageBreak()
                bullets {
                    item("First")
                    if (allowed) allowPageBreak()
                    item("Second")
                }
            }
        }
        skills("Skills", "faCode") {
            entry("One", listOf("a"))
            if (allowed) allowPageBreak()
            entry("Two", listOf("b"))
        }
    }
}
