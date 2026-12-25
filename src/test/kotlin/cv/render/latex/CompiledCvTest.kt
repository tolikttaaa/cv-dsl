package cv.render.latex

import cv.contract.check.ContractSamples
import cv.dsl.cv
import cv.model.CodeHost
import cv.model.CvColor
import cv.model.Organization
import cv.testing.compilePdf
import cv.testing.sampleCv
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Compiles CVs that use every element, so a broken command of `cvdsl.cls`
 * cannot go unnoticed.
 */
class CompiledCvTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `header, contacts and every section type reach the PDF`() {
        val pdf = sampleCv.compilePdf(directory)

        // Header and footer
        pdf.assertContains("Ada Lovelace", "Computing pioneer & mathematician", "Ada Lovelace — CV")
        // Contacts
        pdf.assertContains(
            "ada@example.com",
            "github.com/ada",
            "linkedin.com/in/ada-lovelace",
            "+44 20 0000 0000",
            "t.me/ada",
            "leetcode.com/u/ada",
            "London, UK",
        )
        // Summary with styled text and bullets
        pdf.assertContains("Summary", "I turn algorithms into practical machines.", "Analytical Engine collaborator")
        // Experience, projects
        pdf.assertContains("Mathematician, Analytical Engines, London 1842 – 1843", "Algorithms Mathematics")
        pdf.assertContains("Note G, Independent 1843", "A method for calculating Bernoulli numbers.", "Research")
        // Skills, education, references
        pdf.assertContains("Technical Algorithms, Bernoulli numbers")
        pdf.assertContains("1828 – 1835 Private study: University of London, London")
        pdf.assertContains("Charles Babbage", "Inventor", "Analytical Engine, 1833 – 1852", "charles@example.com")
    }

    @Test
    fun `references stand in rows of three, and a long address wraps without a hyphen`() {
        val names = listOf("Charles Babbage", "Mary Somerville", "Luigi Menabrea", "Augustus De Morgan")
        val address = "augustus.de.morgan@mathematics.university-college.example.com"
        val pdf = cv {
            firstName = "Ada"
            lastName = "Lovelace"
            references("References", "faQuoteLeft") {
                names.forEach { name ->
                    referee(name, "Professor", Organization("University"), "1840") {
                        if (name == names.last()) email(address)
                    }
                }
            }
        }.compilePdf(directory)

        assertEquals(0f, pdf.distance(names[0], names[1]))
        assertEquals(0f, pdf.distance(names[0], names[2]))
        assertTrue(pdf.distance(names[0], names[3]) > 0f)
        assertFalse(address in pdf.text, "The address fits on one line, so the test checks nothing:\n${pdf.text}")
        pdf.assertContains(address)
    }

    @Test
    fun `a contact without a place to break stays in its column`() {
        val handle = "verylongbutvalidgithubusername123456"
        val pdf = cv {
            firstName = "Ada"
            lastName = "Lovelace"
            pdf { fontSize = 16.0 }
            references("References", "faQuoteLeft") {
                for (contact in listOf(handle, "next", "ab{c}d")) {
                    referee("Charles Babbage", "Inventor", Organization("Engines"), "1833") { github(contact) }
                }
            }
        }.compilePdf(directory)

        assertFalse("Overfull" in directory.resolve("cv.log").readText())
        pdf.assertContains("github.com/next", "ab{c}d")
        assertEquals(setOf(handle, "next", "ab%7Bc%7Dd").map { "https://github.com/$it" }.toSet(), pdf.links)
    }

    @Test
    fun `empty optional values leave no punctuation behind`() {
        val lines = ContractSamples.minimal.compilePdf(directory).text.lines().map { it.trim().lowercase() }

        fun firstLineOf(section: String) = lines[lines.indexOfFirst { it.endsWith(section) } + 1]
        assertEquals("note g", firstLineOf("projects"))
        assertEquals("charles babbage", firstLineOf("references"))
    }

    @Test
    fun `every code host and text color compiles`() {
        val pdf = cv {
            firstName = "Ada"
            lastName = "Lovelace"
            tagline = "Pioneer"
            footerText = "CV"
            summary("Summary", "faUser") {
                CvColor.entries.forEach { color ->
                    paragraph("Text in ${color.name}.") { colored(color, color.name) }
                }
            }
            projects("Projects", "faLaptop") {
                CodeHost.entries.forEach { host ->
                    project("Project", Organization.repository(host, "ada", "on-${host.name}"), "1843", listOf("Tag")) {
                        paragraph("Hosted.")
                    }
                }
            }
        }.compilePdf(directory)

        CvColor.entries.forEach { pdf.assertContains("Text in ${it.name}.") }
        CodeHost.entries.forEach { pdf.assertContains("on-${it.name} | ${it.displayName}") }
    }
}
