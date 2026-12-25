package cv.render.latex

import cv.contract.CvContract
import cv.contract.check.ContractSamples
import cv.testing.Lualatex
import cv.testing.TestTemplate
import cv.testing.compilePdf
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * Small templates work as `cvdsl-base.sty` documents it. A template that does not
 * fit the contract gets a message that says what is wrong.
 */
class LatexTemplateTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `the documented example works`() {
        val pdf = ContractSamples.complete.compilePdf(directory, TestTemplate("plain", plain))
        pdf.assertContains("Ada Lovelace", "+44 20 0000 0000, ada@example.com, London, UK")
        pdf.assertContains("Analytical Engines — Mathematician, London", "Translated an article.")
    }

    @Test
    fun `no section is lost in a table that is typeset several times`() {
        val table = """\begin{tabularx}{\linewidth}{p{4cm}X}""" +
            """\cvdslUseSection{skills} & \cvdslUseRemainingSections\end{tabularx}"""
        val template = plain.replace("""\cvdslUseRemainingSections""", table) + "\n" + """\RequirePackage{tabularx}"""

        val pdf = ContractSamples.complete.compilePdf(directory, TestTemplate("plain", template))

        for (title in ContractSamples.complete.sections.map { it.title }) {
            assertEquals(1, Regex("^(.* )?$title( .*)?$", RegexOption.MULTILINE).findAll(pdf.text).count(), pdf.text)
        }
    }

    @Test
    fun `a layout chooses the command and the separator of every list`() {
        val template = plain
            .replace("""\cvdslField{skills}""", """\cvdslFieldItems{skills}{\bracket}{ + }""")
            .replace("""\cvdslField{contacts}""", """\cvdslFieldItems{contacts}{\bracket}{ + }""")

        val pdf = ContractSamples.complete
            .compilePdf(directory, TestTemplate("plain", template + "\n" + """\newcommand\bracket[1]{[#1]}"""))

        pdf.assertContains("[Algorithms] + [Bernoulli numbers]", "[charles@example.com] + [+44 20 0000 0001] + [t.me/")
    }

    @Test
    fun `a type without a layout is reported once by name`() {
        assertEquals(
            listOf("""Template "plain" has no layout for "contact""""),
            errors(plain.replace("""\cvdslObjectLayout{contact}""", """\cvdslObjectLayout{other}""")),
        )
        assertEquals(
            listOf("""Template "plain" has no layout for "education""""),
            errors(plain.replace("""\cvdslObjectLayout{education}""", """\cvdslObjectLayout{other}""")),
        )
        assertEquals(
            listOf("""Template "plain" has no layout for "talk" or "item""""),
            errors(plain.replace("""\cvdslObjectLayout{item}""", """\cvdslObjectLayout{other}""")),
        )
        assertEquals(
            listOf("""Template "plain" has no layout for "summary""""),
            errors(plain.replace("""\cvdslSectionLayout{*}""", """\cvdslSectionLayout{other}""")).take(1),
        )
    }

    @Test
    fun `a type that the CV defines looks like an item unless it has its own layout`() {
        fun pdf(name: String, layouts: String) =
            ContractSamples.complete.compilePdf(directory.resolve(name), TestTemplate("plain", plain + "\n" + layouts))

        val item = pdf("item", """\cvdslObjectLayout{item}{Item \cvdslField{title}: \cvdslField{details}\par}""")
        item.assertContains("Item Notes on the Engine & more: Room: Main hallAudience: 300 people")

        val talk = """\cvdslObjectLayout{talk}{\cvdslField{title} in \cvdslField{room} for \cvdslField{audience}}""" +
            """\cvdslSectionLayout{talk}{My \cvdslSectionField{type}: \cvdslObjects}"""
        pdf("talk", talk).assertContains("My talk: Notes on the Engine & more in Main hall for 300 people")

        val work = """\cvdslObjectLayout{work}{\cvdslField{role}, team of \cvdslField{teamSize}\par}"""
        pdf("work", work).assertContains("Mathematician, team of 2")
    }

    @Test
    fun `a section that is not shown is an error unless it is left out on purpose`() {
        val remaining = """\cvdslUseRemainingSections"""
        assertEquals(
            listOf("""Template "plain" does not show the section "skills""""),
            errors(plain.replace(remaining, "$remaining[skills]")),
        )

        val onPurpose = TestTemplate("plain", plain.replace(remaining, """\cvdslOmitSection{skills}$remaining"""))
        val pdf = ContractSamples.complete.compilePdf(directory, onPurpose)
        assertFalse("Skills" in pdf.text, pdf.text)
    }

    @Test
    fun `different versions of the contract are an error`() {
        val version = CvContract.VERSION
        val next = version + 1
        assertEquals(
            listOf(
                """Template "plain" is made for version $next of the template contract, """ +
                    "but this version of cv-dsl uses version $version",
            ),
            errors(plain.replace("{plain}{$version}", "{plain}{$next}")),
        )
        assertEquals(
            listOf("The document uses version $next of the template contract, but cvdsl-base.sty has version $version"),
            errors(plain) { it.replace("""\cvdslContract{$version}""", """\cvdslContract{$next}""") },
        )
    }

    @Test
    fun `a class that is not a template is an error`() {
        val errors = errors("""\LoadClass{article}""")
        assertEquals("The document class is not a cv-dsl template", errors.first())
    }

    /**
     * Compiles the complete sample with [template] after a [change] of `cv.tex`.
     * Returns the errors of `cvdsl-base.sty` without the name of the package.
     */
    private fun errors(template: String, change: (String) -> String = { it }): List<String> {
        LatexRenderer.render(ContractSamples.complete, directory)
        TestTemplate("plain", template).applyTo(directory)
        val document = directory.resolve("cv.tex")
        document.writeText(change(document.readText()))
        return Lualatex.errors(directory, "cv.tex")
            .map { it.removePrefix("Package cvdsl-base Error: ").removeSuffix(".") }
    }

    private companion object {
        /** The documented example with layouts for the types that it leaves out. */
        val plain: String = TestTemplate.documentedExample + "\n" + """
            \cvdslObjectLayout{summary}{\cvdslField{description}\cvdslMark\par}
            \cvdslObjectLayout{skill}{\cvdslField{category}: \cvdslField{skills}\cvdslMark\par}
            \cvdslObjectLayout{project}{\cvdslField{name}\cvdslMark\par}
            \cvdslObjectLayout{education}{\cvdslField{degree}\cvdslMark\par}
            \cvdslObjectLayout{referee}{\cvdslField{name}, \cvdslField{contacts}\cvdslMark\par}
            \cvdslObjectLayout{item}{\cvdslField{title}\cvdslMark\par}
        """.trimIndent()
    }
}
