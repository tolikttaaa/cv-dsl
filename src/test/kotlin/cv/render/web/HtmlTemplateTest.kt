package cv.render.web

import cv.contract.SectionKind
import cv.contract.toDocument
import cv.dsl.CvBuilder
import cv.model.Organization
import cv.model.RenderTarget
import cv.testing.namedCv
import org.junit.jupiter.api.Nested
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The syntax of HTML templates and the messages for their mistakes. */
class HtmlTemplateTest {
    @Nested
    inner class Values {
        @Test
        fun `a block shows an optional value or its replacement`() {
            val layout = "{{role}}{{#location}} in {{location}}{{/location}}{{^location}}, remote{{/location}}"
            assertEquals("Engineer in London", work(layout, location = "London"))
            assertEquals("Engineer, remote", work(layout, location = ""))
        }

        @Test
        fun `a block is repeated for each item of a list`() {
            val list = "<ul>{{#tags}}<li title='{{.}}'>{{.}}</li>{{/tags}}</ul>"
            val layout = "{{?tags}}$list{{/tags}}{{^tags}}{{dates}}{{/tags}}"
            assertEquals(
                "<ul><li title='C, C++'>C, C++</li><li title='Go'>Go</li></ul>",
                work(layout, tags = listOf("C, C++", "Go")),
            )
            assertEquals("2020", work(layout, tags = emptyList()))
            assertEquals("C, C++, Go", work("{{tags}}", tags = listOf("C, C++", "Go")))
        }

        @Test
        fun `the fields of a contact are available in its block`() {
            val layout = """
                {{#contacts}}
                {{document.firstName}}: {{text}}{{#url}} <a href='{{url}}'>{{/url}} {{icon:kind}}
                {{/contacts}}
            """.trimIndent()
            val page = page(layout) { social { row { phone("1"); github("ada") } } }
            assertEquals(
                """
                Ada: 1 <i class="fa-solid fa-phone" aria-hidden="true"></i>
                Ada: github.com/ada <a href='https://github.com/ada'> <i class="fa-brands fa-github" aria-hidden="true"></i>
                """.trimIndent(),
                page.trimEnd(),
            )
        }

        @Test
        fun `an object can use the fields of its section and of the document`() {
            val layout = "{{role}}, {{work.role}}, {{section.title}}, {{document.lastName}}"
            assertEquals("Engineer, Engineer, Experience, Lovelace", work(layout))
        }

        @Test
        fun `values are escaped and never read as a template`() {
            val text = "{{lastName}} {{#x}} <b>'\"&"
            val escaped = "{{lastName}} {{#x}} &lt;b&gt;&#39;&quot;&amp;"
            assertEquals("<a title=\"$escaped\">$escaped</a>", work("<a title=\"{{location}}\">{{location}}</a>", text))
            assertEquals("$escaped/$escaped", work("{{tags}}/{{#tags}}{{.}}{{/tags}}", tags = listOf(text)))
            assertEquals("<b>$escaped</b>", work("<b>{{description}}</b>", description = text))
            assertEquals("<b>$escaped</b>", work("<b>{{company}}</b>", company = text))
        }

        @Test
        fun `comments and lines with only the start or the end of a block leave no empty line`() {
            val layout = """
                <ul>
                  {{! All
                      tags. }}
                  {{#tags}}
                  <li>{{.}}</li>
                  {{/tags}}
                </ul>{{! end }}
            """.trimIndent()
            assertEquals("<ul>\n  <li>a</li>\n  <li>b</li>\n</ul>", work(layout, tags = listOf("a", "b")))
        }
    }

    @Nested
    inner class Sections {
        private val layouts = mapOf(
            "sections/works.html" to "[{{id}}: {{objects}}]",
            "sections/default.html" to "({{id}}: {{#objects}}{{.}};{{/objects}})",
            "objects/work.html" to "{{role}}",
            "objects/skill.html" to "{{category}}",
        )

        @Test
        fun `a page places sections by name and puts the others where it wants`() {
            assertEquals("$SKILLS | $WORKS", render("{{section:skills}} | {{sections:remaining}}"))
            assertEquals("$WORKS | $SKILLS", render("{{sections:remaining}} | {{section:skills}}"))
            assertEquals("$WORKS\n$SKILLS", render("{{sections}}"))
        }

        @Test
        fun `a page can use the fields of a section without placing it`() {
            assertEquals(
                "#one #two #skills | <b>[one: Engineer]</b><b>[two: Author]</b><b>(skills: A;B;)</b>",
                render("{{#sections}}#{{id}} {{/sections}}| {{#sections}}<b>{{.}}</b>{{/sections}}"),
            )
        }

        @Test
        fun `a page can leave out sections and name sections that a CV does not have`() {
            val omitted = "{{omit:skills}}{{omit:talks}}{{#sections}}{{id}} {{/sections}}| {{sections:remaining}}"
            assertEquals("one two | $WORKS", render(omitted))
            val optional = "{{?section:ID}}yes{{/section:ID}}{{^section:ID}}no{{/section:ID}}" +
                "{{#section:ID}}{{title}}{{.}}{{/section:ID}} {{sections:remaining}}"
            assertEquals("no $WORKS\n$SKILLS", render(optional.replace("ID", "talks")))
            assertEquals("yesSkills$SKILLS $WORKS", render(optional.replace("ID", "skills")))
        }

        @Test
        fun `sections without a layout have a title and an id`() {
            val page = render("{{sections}}", layouts.filterKeys { it.startsWith("objects/") })
            assertContains(page, "<section id=\"one\">\n<h2>One</h2>\nEngineer\n</section>")
        }

        @Test
        fun `every section has to be shown exactly once`() {
            assertFails(
                "test/index.html does not show the section \"skills\". Place it with {{section:skills}} or " +
                    "{{sections:remaining}}, or leave it out on purpose with {{omit:skills}}",
            ) { render("{{section:one}}{{section:two}}{{#sections}}{{title}}{{/sections}}") }
            assertFails(
                "test/index.html does not show the section \"skills\". Place it with {{section:skills}}, or " +
                    "leave it out on purpose with {{omit:skills}}",
            ) { render("{{#section:skills}}{{title}}{{/section:skills}}{{sections:remaining}}") }
            assertFails("test/index.html shows the section \"two\" twice") { render("{{section:two}}{{sections}}") }
            assertFails(
                "test/index.html:2: The CV has no such section as {{section:talks}}. " +
                    "Use {{#section:talks}}{{.}}{{/section:talks}} if the template also supports CVs without it",
            ) { render("{{sections:remaining}}\n{{section:talks}}") }
        }

        @Test
        fun `the objects of a section have to be shown`() {
            for (layout in listOf("{{title}}", "{{#objects}}<hr>{{/objects}}", "{{^objects}}{{objects}}{{/objects}}")) {
                assertFails(
                    "Template \"test\" shows nothing of an object in the section \"skills\", which has the fields " +
                        "category, skills. The layout of \"skills\" sections needs {{objects}}, and " +
                        "objects/skill.html needs a value that every object has",
                ) { render("{{sections}}", layouts + ("sections/skills.html" to layout)) }
            }
        }

        @Test
        fun `an object needs a value on the page`() {
            val lost = listOf(
                "<!-- later -->",
                "<hr>",
                "{{section.title}}",
                "<p>{{location}}</p>",
                "{{#location}}{{role}}{{/location}}",
                "{{#document.contacts}}{{text}}{{/document.contacts}}",
            )
            for (layout in lost) {
                assertFails("which has the fields role, company, dates. ") {
                    render("{{sections}}", layouts + ("objects/work.html" to layout))
                }
            }
            for (layout in listOf("<meter title='{{category}}'>", "{{#skills}}{{.}}{{/skills}}")) {
                render("{{sections}}", layouts + ("objects/skill.html" to layout))
            }
        }

        @Test
        fun `an empty layout is an error`() {
            for (file in listOf("index.html", "sections/default.html", "objects/skill.html", "objects/contact.html")) {
                for (layout in listOf("", " \n", "{{! later }}")) {
                    val files = layouts + ("index.html" to "{{sections}}") + (file to layout)
                    assertFails("test/$file is empty") { HtmlTemplate("test", read = files::get) }
                }
            }
        }

        @Test
        fun `leaving out a section does not depend on the CV`() {
            val message = "{{omit:skills}} is valid for every CV, so it can neither be a block nor be inside one"
            for (index in listOf("{{#tagline}}{{omit:skills}}{{/tagline}}", "{{#omit:skills}}{{/omit:skills}}")) {
                assertFails(message) { render("$index{{sections}}") }
            }
            assertFails("test/index.html contains both {{section:skills}} and {{omit:skills}}") {
                render("{{omit:skills}}{{sections}}{{?section:skills}}{{/section:skills}}")
            }
        }

        @Test
        fun `the id of a section has to be valid`() {
            for (tag in listOf("{{section:}}", "{{#section: skills}}", "{{omit:my skills}}")) {
                assertFails("test/index.html:1: $tag is unknown here.") { render(tag) }
            }
        }

        private fun render(index: String, files: Map<String, String> = layouts) = page(index, files) {
            experience("One", "faCode", id = "one") {
                work("Engineer", Organization("Acme"), "", "2020") {}
            }
            experience("Two", "faCode", id = "two") {
                work("Author", Organization("Acme"), "", "2020") {}
            }
            skills("Skills", "faCode") {
                entry("A", listOf("a"))
                entry("B", listOf("b"))
            }
        }
    }

    @Test
    fun `the example in the documentation works`() {
        val files = Path.of("docs/architecture.md").readText().replace("\r\n", "\n").split("```html\n").drop(1)
            .map { it.substringBefore("```") }
            .associateBy { it.substringAfter("{{! ").substringBefore(" }}") }

        val page = page(files.getValue("index.html"), files) {
            social { row { email("ada@example.com") } }
            experience("Experience", "faSuitcase", id = "experience") {
                work("Engineer", Organization("Acme"), "London", "2020", listOf("Go")) { paragraph("Text.") }
            }
            skills("Skills", "faCode") { entry("Technical", listOf("A", "B")) }
        }
        assertEquals(
            """
            <!DOCTYPE html>
            <html lang="en">
            <title>Ada Lovelace</title>
            <aside>
              <ul><li><a href="mailto:ada@example.com">ada@example.com</a></li></ul>
              <section id="skills">
            <h2>Skills</h2>
            <p>Technical: A, B</p>
            </section>
            </aside>
            <main>
              <section id="experience">
            <h2>Experience</h2>
            <h3>Engineer at Acme</h3>
            <p>London</p>
            Text.
            <ul><li>Go</li></ul>
            </section>
            </main>
            </html>
            """.trimIndent(),
            page,
        )
    }

    @Nested
    inner class Mistakes {
        @Test
        fun `an unknown name is reported with its file and line and the names that exist`() {
            val error = assertFailsWith<IllegalArgumentException> { work("<h3>\n{{role}}\n{{salary}}</h3>") }
            assertEquals(
                "test/objects/work.html:3: {{salary}} is unknown here. Available are role, company, location, dates, " +
                    "description, tags, details, section.id, section.type, section.title, section.icon, " +
                    "document.firstName, document.lastName, document.tagline, document.photo, " +
                    "document.footer, document.language, " +
                    "document.contacts",
                error.message,
            )
            // The names of other objects need their type, so a new field never changes the meaning of a name.
            val tags = listOf("{{#salary}}", "{{.}}", "{{}}", "{{title}}", "{{contacts}}", "{{document.role}}")
            for (tag in tags + listOf("{{objects}}", "{{section.objects}}", "{{section:x}}", "{{omit:x}}")) {
                assertFails("test/objects/work.html:1: $tag is unknown here.") { work(tag) }
            }
            assertFails("test/index.html:1: {{role}} is unknown here.", "sections:remaining, section:<id>, omit:<id>") {
                HtmlTemplate("test") { "{{role}}" }
            }
        }

        @Test
        fun `a mistake is found even if no CV uses the layout`() {
            val allTypes = SectionKind.entries.associate { "sections/${it.typeName}.html" to "{{objects}}" }
            for (file in listOf("objects/referee.html", "sections/default.html")) {
                assertFails("test/$file:1: {{phone}} is unknown here.") {
                    page("{{sections}}", allTypes + (file to "{{phone}}"))
                }
            }
        }

        @Test
        fun `a contact cannot contain all contacts`() {
            for (name in listOf("contacts", "document.contacts")) {
                assertFails("test/objects/contact.html:1: {{#$name}} is unknown here.") {
                    page("{{contacts}}", mapOf("objects/contact.html" to "{{#$name}}{{.}}{{/$name}}"))
                }
            }
        }

        @Test
        fun `blocks have to end in the right order`() {
            assertFails("test/objects/work.html:2: {{#tags}} has no end") { work("\n{{#tags}}{{.}}") }
            assertFails("test/objects/work.html:1: {{/tags}} ends no block") { work("{{/tags}}") }
            assertFails("test/objects/work.html:1: {{/tags}} does not end {{^location}}") {
                work("{{#tags}}{{^location}}{{/tags}}{{/location}}")
            }
            assertFails("test/objects/work.html:3: \"{{\" is not closed by \"}}\"") { work("a\nb\n{{role} c") }
        }

        @Test
        fun `HTML cannot be a part of an attribute`() {
            val message = "work.html:1: {{company}} contains HTML, so it cannot be used in the attribute \"title\""
            assertFails(message) { work("<a title='{{company}}'>") }
            assertFails(message) { work("<a data-text='a > b' title=\"{{company}}\">") }
            assertFails(message) { work("<a {{#location}}title='{{location}}, {{company}}'{{/location}}>") }
            assertFails("{{.}} contains HTML") { page("{{#contacts}}<a title='{{.}}'>{{/contacts}}") }
        }

        @Test
        fun `values inside a tag need quotes`() {
            val message = "{{role}} can be used inside an HTML tag only in a quoted attribute, " +
                "such as title=\"{{role}}\""
            val layouts = listOf(
                "<a title={{role}}>",
                "<a title = {{role}}>",
                "<a title=x\"{{role}}\">",
                "<a href=/x?a=\"{{role}}\">",
                "<a {{role}}>",
                "<{{role}}>",
                "</{{role}}>",
                "<h{{role}}>",
                "<!{{role}}>",
                "<!-{{role}}>",
            )
            for (layout in layouts) assertFails(message) { work(layout) }
        }

        @Test
        fun `values cannot be used where they are not shown or not escaped`() {
            assertFails("{{role}} cannot be used in <script>") { work("<SCRIPT>if (a < b) '{{role}}'</script>") }
            assertFails("{{role}} cannot be used in <style>") { work("<style media='all'>{{role}}</style>") }
            // Only SVG has empty elements with a slash.
            assertFails("{{role}} cannot be used in <style>") { work("<svg></svg><style/>{{role}}</style>") }
            assertFails("{{role}} cannot be used in <iframe>") { work("<iframe>{{role}}</iframe>") }
            assertFails("{{role}} cannot be used in an HTML comment") { work("<!-- <b> {{role}} -->") }
            assertFails("{{role}} cannot be used in the attribute \"srcdoc\"") {
                work("<iframe srcdoc='{{role}}'></iframe>")
            }
            assertFails("{{role}} cannot be used in the attribute \"onclick\"") {
                work("<a onClick = \"f('{{role}}')\">")
            }
            assertFails("{{company}} contains HTML, so it cannot be used in <title>") {
                work("<title>{{role}} {{company}}</title>")
            }
        }

        @Test
        fun `values can be used after any other HTML`() {
            val before = listOf(
                "<script>if (a < b) '</p>'</script>",
                "<!-- \" <b -->",
                "<p class=x title='>'>1 < 2</p>",
                "1 <\r\n",
                "it's ",
                "<input disabled value=a/><br/>",
                "<svg viewBox=\"0 0 4 4\"><title/><style/><path d='M1 1'/></svg>",
                "<svg></svg><title>\"<svg>'</title >",
            )
            assertEquals("1 <\r\nEngineer", work("1 <\r\n{{role}}"))
            for (html in before) {
                val page = work("$html<b title=\"{{role}}\">{{company}}</b>")
                assertEquals("$html<b title=\"Engineer\">Acme</b>", page)
            }
        }

        @Test
        fun `a tag of the template cannot hide where a value is`() {
            assertFails("{{role}} cannot be used in <script>") {
                work("<scr{{! x }}ipt type='text/plain'>{{role}}</script>")
            }
            assertFails("{{role}} cannot be used in an HTML comment") { work("<!-{{! x }}- {{role}} -->") }
            assertFails("{{#role}} starts in the HTML tag <scr>, but ends in the HTML tag <script>") {
                work("<scr{{#role}}ipt{{/role}}>{{role}}</script>")
            }
        }

        @Test
        fun `a block and a file have to end where they started`() {
            assertFails("{{#location}} starts in the text of the page, but ends in the attribute \"title\"") {
                work("{{#location}}<a title='{{/location}}'>")
            }
            assertFails("test/objects/work.html: The file ends inside the attribute \"title\"") {
                work("{{role}}<a title='>")
            }
        }

        @Test
        fun `missing files are reported by name`() {
            assertFails("Template \"test\" has no index.html") { HtmlTemplate("test") { null } }
            val error = assertFailsWith<IllegalStateException> { work("", files = emptyMap()) }
            assertEquals("Template \"test\" has no layout for \"work\"", error.message)
        }
    }

    /** Renders one position with this [layout]. */
    private fun work(
        layout: String,
        location: String = "",
        tags: List<String> = emptyList(),
        description: String = "",
        company: String = "Acme",
        files: Map<String, String> = mapOf("sections/works.html" to "{{objects}}", "objects/work.html" to layout),
    ): String = page("{{sections}}", files) {
        experience("Experience", "faSuitcase", id = "experience") {
            work("Engineer", Organization(company), location, "2020", tags) { paragraph(description) }
        }
    }

    /** Renders a CV with a template of these files. */
    private fun page(
        index: String,
        files: Map<String, String> = emptyMap(),
        content: CvBuilder.() -> Unit = {},
    ): String {
        val document = namedCv(content).toDocument(RenderTarget.WEB)
        val template = HtmlTemplate("test", document.types, (files + ("index.html" to index))::get)
        return template.render(document).removeSuffix("\n")
    }

    private fun assertFails(vararg messages: String, block: () -> Unit) {
        val error = assertFailsWith<IllegalArgumentException> { block() }
        messages.forEach { assertContains(error.message.orEmpty(), it) }
    }

    private companion object {
        /** The sections of the test CV in the layouts of [Sections]. */
        const val WORKS = "[one: Engineer]\n[two: Author]"
        const val SKILLS = "(skills: A;B;)"
    }
}
