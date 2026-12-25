package cv.render.latex

import cv.dsl.cv
import cv.model.CodeHost
import cv.model.CvColor
import cv.model.Organization
import cv.testing.compilePdf
import cv.testing.sampleCv
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.test.Test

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
        pdf.assertContains("Charles Babbage", "Inventor", "Analytical Engine (1833 – 1852)", "charles@example.com")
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
