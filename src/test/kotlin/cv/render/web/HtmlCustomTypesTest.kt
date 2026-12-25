package cv.render.web

import cv.contract.toDocument
import cv.dsl.CvBuilder
import cv.dsl.ItemBuilder
import cv.dsl.fieldsOf
import cv.model.CustomField
import cv.model.Organization
import cv.model.RenderTarget
import cv.testing.namedCv
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** HTML templates and the fields and types that a CV adds. */
class HtmlCustomTypesTest {
    @Test
    fun `a layout uses the fields of its own type`() {
        val layout = "{{title}} at {{venue}}, {{talk.venue}}{{^room}}, no room{{/room}} ({{section.type}})"
        val page = talk("objects/talk.html" to layout) { field("venue", "Royal Society"); field("room", "") }
        assertEquals("Notes at Royal Society, Royal Society, no room (talk)", page)
    }

    @Test
    fun `an own type without a layout looks like an item`() {
        val item = "objects/item.html" to "{{item.title}}{{#details}}, {{label}}={{value}} [{{name}}]{{/details}}"
        assertEquals("Notes, Venue=Royal Society [venue]", talk(item))
        assertEquals("Royal Society", talk(item, "objects/talk.html" to "{{venue}}"))

        val error = assertFailsWith<IllegalStateException> { talk() }
        assertEquals("Template \"test\" has no layout for \"talk\" or \"item\"", error.message)
    }

    @Test
    fun `an own type can have a layout for its sections`() {
        val item = "objects/item.html" to "{{title}}"
        assertEquals("<b>Notes</b>", talk(item, "sections/talk.html" to "<b>{{objects}}</b>"))
        assertEquals(
            "talk talks: Notes",
            page(listOf(item, "sections/talk.html" to "{{type}} {{id}}: {{objects}}")) {
                objects("Talks", "faMicrophone", id = "talks", type = "talk") { item { field("title", "Notes") } }
            },
        )
    }

    @Test
    fun `details have a layout of the template or a simple one`() {
        val item = "objects/item.html" to "{{details}}"
        assertEquals("Venue: Royal Society", talk(item))
        val detail = "objects/detail.html" to "<i>{{label}}</i> {{value}}{{document.tagline}}"
        assertEquals("<i>Venue</i> Royal Society", talk(item, detail))
        assertEquals(
            "Venue: The &lt;b&gt; <strong>hall</strong>\nRoom &amp; floor: 1",
            talk(item) {
                field("venue") { +"The <b> "; bold("hall") }
                field("room", "1", label = "Room & floor")
            },
        )
    }

    @Test
    fun `an entry of cv-dsl has its extra fields`() {
        val layout = "{{role}}: {{teamSize}}{{#details}} ({{label}} {{value}}){{/details}}"
        assertEquals("Engineer: 8 (Team size 8)", work(layout, fieldsOf("teamSize" to "8")))
        assertEquals("Engineer: ", work("{{role}}: {{teamSize}}{{details}}", fieldsOf("teamSize" to "")))
    }

    @Test
    fun `a plain field can be used in an attribute, and a styled one cannot`() {
        val layout = "<a title='{{note}}'>{{role}}</a>"
        assertEquals("<a title='&lt;b&gt;'>Engineer</a>", work(layout, fieldsOf("note" to "<b>")))
        assertFails("{{note}} contains HTML, so it cannot be used in the attribute \"title\"") {
            work(layout, fieldsOf { field("note") { bold("x") } })
        }
    }

    @Test
    fun `an unknown name is reported with the names of this CV`() {
        assertFails(
            "test/objects/talk.html:1: {{venu}} is unknown here. " +
                "Available are title, subtitle, dates, url, description, tags, details, venue, section.id,",
        ) { talk("objects/talk.html" to "{{venu}}") }
        assertFails("test/objects/item.html:1: {{venue}} is unknown here.") { talk("objects/item.html" to "{{venue}}") }
        assertFails("test/objects/detail.html:1: {{role}} is unknown here. Available are name, label, value, ") {
            work("{{role}}", emptyList(), "objects/detail.html" to "{{role}}")
        }
    }

    @Test
    fun `an entry without a value on the page names the layout that is used`() {
        assertFails("and objects/item.html needs a value that every object has") {
            talk("objects/item.html" to "{{subtitle}}")
        }
        assertFails("and objects/talk.html needs a value that every object has") {
            talk("objects/talk.html" to "{{subtitle}}", "objects/item.html" to "{{title}}")
        }
        // A value inside of a detail belongs to the entry around it.
        assertEquals("Royal Society", talk("objects/item.html" to "{{#details}}{{value}}{{/details}}"))
    }

    /** Renders one entry of the type `talk` with these layouts. */
    private fun talk(
        vararg files: Pair<String, String>,
        fields: ItemBuilder.() -> Unit = { field("venue", "Royal Society") },
    ): String = page(listOf("sections/default.html" to "{{objects}}") + files) {
        objects("Talks", "faMicrophone", id = "talks", type = "talk") {
            item { field("title", "Notes"); fields() }
        }
    }

    /** Renders one position with these extra [fields]. */
    private fun work(layout: String, fields: List<CustomField>, vararg files: Pair<String, String>): String =
        page(listOf("sections/default.html" to "{{objects}}", "objects/work.html" to layout) + files) {
            experience("Jobs", "faSuitcase", id = "jobs") {
                work("Engineer", Organization("Acme"), "", "2020", fields = fields) {}
            }
        }

    private fun page(files: List<Pair<String, String>>, content: CvBuilder.() -> Unit): String {
        val document = namedCv(content).toDocument(RenderTarget.WEB)
        val all = files.toMap() + ("index.html" to "{{sections}}")
        return HtmlTemplate("test", document.types, all::get).render(document).removeSuffix("\n")
    }

    private fun assertFails(message: String, block: () -> Unit) {
        val error = assertFailsWith<IllegalArgumentException> { block() }
        assertContains(error.message.orEmpty(), message)
    }
}
