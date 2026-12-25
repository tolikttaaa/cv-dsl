package cv.render.latex

import cv.contract.check.ContractSamples
import cv.dsl.CvBuilder
import cv.dsl.DescriptionBuilder
import cv.dsl.cv
import cv.dsl.fieldsOf
import cv.model.CodeHost
import cv.model.CvColor
import cv.model.Organization
import cv.testing.compilePdf
import cv.testing.namedCv
import cv.testing.sampleCv
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.readLines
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
    fun `lines with added fields and own types do not run into each other`() {
        val pdf = namedCv {
            experience("Jobs", "faUser", id = "jobs") {
                work("First job", company, "", "2020", listOf("Chip"), fields = fieldsOf("a" to "1")) {
                    bullets { item("Bullet") }
                }
                work("Second job", company, "", "2020", fields = fieldsOf("b" to "2")) {}
            }
            objects("Talks", "faUser", id = "talks", type = "talk") {
                item { field("title", "First talk"); field("c", "3") }
                item { field("title", "Second talk") }
                item { field("title", "Third talk") }
            }
            education("Education", "faUser") {
                entry("2020", fields = fieldsOf("d" to "4")) { +"First degree" }
                entry("2021") { +"Second degree" }
            }
        }.compilePdf(directory)

        val lines = listOf(
            "Bullet", "A: 1", "Chip", "Second job", "B: 2", "First talk", "C: 3", "Second talk", "Third talk",
            "First degree", "D: 4", "Second degree",
        )
        for ((upper, lower) in lines.zipWithNext()) {
            val distance = pdf.distance(upper, lower)
            assertTrue(distance > MINIMUM_LINE, "$distance pt between '$upper' and '$lower'")
        }
        // Entries of one line make a list, larger ones are set apart.
        val afterBody = pdf.distance("C: 3", "Second talk")
        val afterHeading = pdf.distance("Second talk", "Third talk")
        assertTrue(afterBody > 1.25 * afterHeading, "$afterBody pt after a body, $afterHeading pt after a heading")
    }

    @Test
    fun `a section title is never separated from its first entry`() {
        namedCv {
            // The fillers have different heights, so the sections meet the end of a page in many ways.
            repeat(12) { round ->
                for ((type, section) in tallSections) {
                    skills("Filler", "faCode", id = "filler-$round-$type") {
                        repeat(round + 1) { entry("Row", listOf("text")) }
                    }
                    section("$type-$round")
                }
            }
        }.compilePdf(directory)

        val pages = directory.resolve("cv.pagemarks").readLines().filter { it.startsWith("mark ") }
            .map { it.split(" ") }.groupBy({ it[1] }, { it[2].toInt() })
        val titles = pages.filterKeys { "/" !in it }
        assertEquals(2 * 12 * tallSections.size, titles.size)
        val separated = titles.filter { (id, page) -> page.single() != pages.getValue("$id/1").first() }
        assertEquals(emptyMap(), separated)
        for (type in tallSections.keys) {
            val moved = (0 until 12).count { titles["$type-$it"] != titles["filler-$it-$type"] }
            assertTrue(moved > 0, "No $type section starts a new page, so the test checks nothing")
        }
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

    private companion object {
        /** The lines of a paragraph are 12 pt apart. */
        const val MINIMUM_LINE = 11.5f

        private val company = Organization("Acme")
        private val lines: DescriptionBuilder.() -> Unit = { bullets { repeat(6) { item("Line") } } }

        /** A section of every type with one entry that takes several lines. */
        val tallSections = mapOf<String, CvBuilder.(String) -> Unit>(
            "summary" to { id -> summary("Title", "faUser", id = id, block = lines) },
            "works" to { id ->
                experience("Title", "faUser", id = id) { work("Role", company, "", "2020", description = lines) }
            },
            "skills" to { id -> skills("Title", "faUser", id = id) { entry("Row", List(80) { "skill $it" }) } },
            "projects" to { id ->
                projects("Title", "faUser", id = id) { project("Name", company, "2020", description = lines) }
            },
            "education" to { id ->
                education("Title", "faUser", id = id) { entry("2020") { +"Several words. ".repeat(40) } }
            },
            "references" to { id ->
                references("Title", "faUser", id = id) {
                    referee("Name", "Role", company, "2020") { repeat(4) { phone("1") } }
                }
            },
            "own" to { id ->
                objects("Title", "faUser", id = id, type = "talk") {
                    item { field("title", "Name"); description(lines) }
                }
            },
        )
    }
}
