package cv.render.latex

import cv.dsl.CvBuilder
import cv.dsl.DescriptionBuilder
import cv.dsl.fieldsOf
import cv.model.Organization
import cv.testing.CompiledPdf
import cv.testing.compilePdf
import cv.testing.namedCv
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/** The space between two entries of the PDF does not depend on what they contain. */
class EntrySpacingTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `positions have the same space between them`() = assertBodySpaces(bodies + headings) { entries ->
        experience("Title", "faUser", id = "jobs") {
            entries.forEach { work(it.name, company, "", "2020", it.tags, fields = it.extra, description = it.text) }
        }
    }

    @Test
    fun `projects have the same space between them`() = assertBodySpaces(bodies + headings) { entries ->
        projects("Title", "faUser") {
            entries.forEach { project(it.name, company, "2020", it.tags, fields = it.extra, description = it.text) }
        }
    }

    @Test
    fun `entries of an own type have the same space too`() = assertBodySpaces(bodies) { entries ->
        objects("Title", "faUser", id = "talks", type = "talk") {
            for (entry in entries) {
                item {
                    field("title", entry.name)
                    entry.fields.forEach { (name, value) -> field(name, value) }
                    tags(*entry.tags.toTypedArray())
                    description(entry.text)
                }
            }
        }
    }

    @Test
    fun `entries of an own type that are only a heading are a list`() {
        val names = listOf("First", "Second", "Happy", "Last")
        val pdf = namedCv {
            objects("Title", "faUser", id = "talks", type = "talk") { names.forEach { item { field("title", it) } } }
        }.compilePdf(directory)

        pdf.assertSpaces(LINE, names.zipWithNext())
    }

    @Test
    fun `education entries are a list, also if they take several lines`() {
        val words = "Several words about a school. ".repeat(5)
        val pdf = namedCv {
            education("Title", "faUser") {
                entry("1") { +"One line" }
                entry("2") { +"Two lines $words end on x" }
                entry("3") { +"Happy lines $words by g" }
                entry("4", fields = fieldsOf("grade" to "8")) { +"With a field" }
                entry("September 2020 – December 2021") { +"With long dates" }
                entry("6") { +"Last" }
            }
        }.compilePdf(directory)

        pdf.assertSpaces(
            LINE,
            listOf(
                "One line" to "Two lines", "end on x" to "Happy lines", "by g" to "With a field",
                "Grade: 8" to "With long dates", "2021" to "Last",
            ),
        )
    }

    private fun assertBodySpaces(entries: List<Entry>, section: CvBuilder.(List<Entry>) -> Unit) {
        val pdf = namedCv { section(entries) }.compilePdf(directory)

        pdf.assertSpaces(ENTRY, entries.zipWithNext { entry, next -> entry.lastLine to next.name })
        val text = pdf.distance("Line and tags", "One line.")
        val list = pdf.distance("List and tags", "First point")
        assertTrue(abs(text - list) < TOLERANCE, "$text pt from a heading to a text, but $list pt to a list")
    }

    /** Checks the distance from the last line of every entry to the first one of the next entry. */
    private fun CompiledPdf.assertSpaces(expected: Float, lines: List<Pair<String, String>>) {
        for ((last, next) in lines) {
            val space = distance(last, next)
            assertTrue(abs(space - expected) < TOLERANCE, "$space pt, not $expected pt, between '$last' and '$next'")
        }
    }

    private class Entry(
        val name: String,
        val lastLine: String = name,
        val tags: List<String> = emptyList(),
        val fields: Map<String, String> = emptyMap(),
        val text: DescriptionBuilder.() -> Unit = {},
    ) {
        val extra = fieldsOf(*fields.toList().toTypedArray())
    }

    private companion object {
        /** The distance of two lines in a text, and of the last line of an entry with a body to the next entry. */
        const val LINE = 11.96f
        const val ENTRY = 17.83f
        const val TOLERANCE = 0.05f

        private val company = Organization("Acme")

        /** Entries that end in every possible way. Letters such as "g" reach below the line. */
        private val bodies = listOf(
            Entry("Line and tags", "Chip 1", listOf("Chip 1")) { paragraph("One line.") },
            Entry("List and tags", "Chip 2", listOf("Chip 2")) { bullets { item("First point"); item("Second") } },
            Entry("Nothing but tags", "Chip 3", listOf("Chip 3")),
            Entry("Text without letters below", "on x") { paragraph("Words"); paragraph("on x") },
            Entry("Text with letters below", "by g") { paragraph("by g") },
            Entry("Some points", "end of a list") { bullets { item("Start"); item("end of a list") } },
            Entry("Field after text", "Grade: 8", fields = mapOf("grade" to "8")) { paragraph("Words") },
            Entry("Field alone", "Room: 1", fields = mapOf("room" to "1")),
        )
        private val headings = listOf(Entry("Without a body"), Entry("Another one"))
    }
}
