package cv.render.latex

import cv.contract.ContactType
import cv.contract.CvContract
import cv.contract.check.ContractCheck
import cv.contract.check.ContractSamples
import cv.contract.toDocument
import cv.model.CodeHost
import cv.model.Cv
import cv.model.RenderTarget
import cv.testing.CompiledPdf
import cv.testing.Lualatex
import cv.testing.TestTemplate
import cv.testing.compilePdf
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.extension
import kotlin.io.path.readText
import kotlin.io.path.walk
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** The LaTeX sources contain only data, and any template that knows the contract can show them. */
class LatexContractTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `the built-in template implements the contract`() {
        val pdfs = compileSamples("cvdsl", template = null)

        val complete = pdfs.getValue(ContractSamples.complete)
        assertShowsEverything(complete)
        complete.assertContains("Team size: 2 · Budget: 100% {private}", "Level: Expert", "Pages: 66")
        complete.assertContains("Tutor: Augustus De Morgan", "Relation: Co-author")
        complete.assertContains("Room: Main hall · Audience: 300 people")
        complete.assertContains("Notes on the Engine & more, Royal Society June 1843")
        pdfs.getValue(ContractSamples.minimal).assertContains("Mathematician", "Charles Babbage", "First talk")
    }

    @Test
    fun `an unrelated template implements the contract`() {
        val pdfs = compileSamples("sidebar", TestTemplate.sidebar)

        val complete = pdfs.getValue(ContractSamples.complete)
        assertShowsEverything(complete)
        complete.assertContains("#Algorithms | #C, C++ | #1 ... 4", "Mathematician in London", "(London)")
        complete.assertContains("Team size = 2 / Budget = 100% {private}", "Level = Expert", "Pages = 66")
        complete.assertContains("Tutor = Augustus De Morgan", "Relation = Co-author")
        complete.assertContains("Room = Main hall / Audience = 300 people")
        complete.assertContains("Notes on the Engine & more by Royal Society June 1843")
        val minimal = pdfs.getValue(ContractSamples.minimal)
        minimal.assertContains("Mathematician", "Charles Babbage", "First talk")
        for (leftover in listOf(" in ", " for ", " by ", "()", "#", "|", ",", "=", "/", "More")) {
            assertFalse(leftover in minimal.text.replace("London, UK", ""), "'$leftover' in\n${minimal.text}")
        }
    }

    @Test
    fun `the sources use only documented commands and standard LaTeX`() {
        ContractSamples.all.forEach { (name, sample) -> LatexRenderer.render(sample, directory.resolve(name)) }
        val sources = directory.walk().filter { it.extension == "tex" }.map { it.readText() }.toList()

        val commands = sources.flatMap { source -> Regex("""\\[A-Za-z@]+""").findAll(source).map { it.value } }.toSet()
        val (own, other) = commands.partition { it.startsWith("""\cvdsl""") }
        own.forEach { assertContains(basePackage, "DocumentCommand $it ") }
        assertEquals(emptyList(), other.filterNot { it in STANDARD_COMMANDS || Regex("""\\fa[A-Z]\w*""").matches(it) })
    }

    @Test
    fun `every contact and code host has an icon`() {
        val contacts = ContractSamples.complete.toDocument(RenderTarget.PDF).contacts.flatten()
        val names = contacts.map { it[ContactType.kind] } + CodeHost.entries.map { it.name.lowercase() }
        names.forEach { assertContains(basePackage, """\cvdslSetIcon{$it}{\fa""") }
    }

    /** Compiles all samples and returns their PDFs. */
    private fun compileSamples(name: String, template: TestTemplate?): Map<Cv, CompiledPdf> {
        // ContractCheck would report the skip of a test without LuaLaTeX as a problem.
        Lualatex.executable()
        val pdfs = mutableMapOf<Cv, CompiledPdf>()
        // A type without a layout is an error of LaTeX, so the samples find it.
        val problems = ContractCheck.problems(name, CvContract.objectTypes.toSet()) {
            pdfs[it] = it.compilePdf(directory.resolve("$name-${pdfs.size}"), template)
        }
        assertEquals(emptyList(), problems)
        return pdfs
    }

    private fun assertShowsEverything(pdf: CompiledPdf) {
        pdf.assertContains("Mathematician & writer", "+44 20 0000 0000", "ada@example.com", "London, UK")
        pdf.assertContains("I turn algorithms into practical machines, 100% by hand.", "symbols {beyond} arithmetic")
        pdf.assertContains("Analytical Engines", "1842 – 1843", "Translated an article.", "Technical")
        pdf.assertContains("Algorithms, Bernoulli numbers", "Note G", "engine | GitHub", "Private study")
        pdf.assertContains("Charles Babbage", "Inventor", "1833 – 1852", "+44 20 0000 0001")
        pdf.assertContains("t.me/charles_babbage", "linkedin.com/in/charles-babbage", "leetcode.com/u/charles")
        pdf.assertContains("charles@example.com", "github.com/charles")
        pdf.assertContains("How a machine could write music.", "With a demonstration.", "Cards, punched")
        assertContains(pdf.links, "https://example.com/a_b?c=d#e")
        assertContains(pdf.links, "https://github.com/ada/engine")
        assertContains(pdf.links, "mailto:charles@example.com")
        assertContains(pdf.links, "https://example.com/society")
        assertContains(pdf.links, "https://example.com/talk_1#notes")
    }

    private companion object {
        val STANDARD_COMMANDS = setOf(
            """\documentclass""", """\usepackage""", """\begin""", """\end""", """\item""", """\textbf""", """\emph""",
            """\mbox""", """\textbackslash""", """\textasciitilde""", """\textasciicircum""",
        )

        val basePackage: String =
            checkNotNull(LatexContractTest::class.java.getResource("template/cvdsl-base.sty")).readText()
    }
}
