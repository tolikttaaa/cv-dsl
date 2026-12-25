package cv.contract

import cv.dsl.CvBuilder
import cv.dsl.ItemBuilder
import cv.dsl.fieldsOf
import cv.model.CustomField
import cv.model.Organization
import cv.model.RenderScope
import cv.model.RenderTarget
import cv.testing.namedCv
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** Fields and types that a CV adds to the contract. */
class CvTypesTest {
    @Test
    fun `an object has its added fields by name and as a list with labels`() {
        val work = document { position(fieldsOf("teamSize" to "8", "office" to "")) }.sections.single().objects.single()

        assertEquals("work", work.type.typeName)
        assertEquals("Engineer", work[WorkType.role])
        assertEquals("8", work.text("teamSize"))
        assertEquals(listOf("teamSize: Team size"), work.details())
        // It is known, although it is empty here.
        assertNull(work.text("office"))
    }

    @Test
    fun `an entry of an own type has the fields of an item and its own ones`() {
        val section = document {
            talks {
                field("title", "Notes")
                field("subtitle") { link("https://example.com", "Royal Society") }
                field("dates", "1843")
                field("url", "https://example.com/notes")
                field("venue", "Main hall")
                description { paragraph("One.") }
                description { paragraph("Two.") }
                tags("a", "b")
                tags("c")
            }
        }.sections.single()
        val talk = section.objects.single()

        assertEquals("talk", section.type)
        assertEquals("talk", talk.type.typeName)
        assertEquals("Notes", talk[ItemType.title])
        assertEquals("https://example.com/notes", talk[ItemType.url])
        assertEquals(2, talk[ItemType.description]?.blocks?.size)
        assertEquals(listOf("a", "b", "c"), talk[ItemType.tags])
        assertEquals("Main hall", talk.text("venue"))
        assertEquals(listOf("venue: Venue"), talk.details())
    }

    @Test
    fun `a CV without additions has the types of the contract`() {
        val types = document { position(emptyList()) }.types
        assertEquals(CvContract.objectTypes, types.all)
        assertEquals(emptyList(), types.own)
    }

    @Test
    fun `the types do not depend on what a target shows`() {
        val types = document {
            position(fieldsOf("teamSize" to "8"), RenderScope.only(RenderTarget.PDF))
            talks(scope = RenderScope.only(RenderTarget.PDF)) { field("title", "A"); field("venue", "B") }
            objects("Workshops", "faCode", id = "workshops", type = "talk") {
                item { field("title", "A"); field("seats", "12") }
            }
            objects("Awards", "faAward", id = "awards", type = "award") {}
        }.types

        assertEquals(listOf("teamSize"), types.of(WorkType).addedNames())
        assertEquals(listOf("talk", "award"), types.own.map { it.typeName })
        assertEquals(listOf("venue", "seats"), types.own("talk").addedNames())
        assertEquals(CvContract.objectTypes.size + 2, types.all.size)
    }

    @Test
    fun `a field is plain text as long as no entry uses a style in it`() {
        val types = document {
            position(fieldsOf { field("plain", "a"); field("styled", "a"); field("parts") { +"a"; +"b" } })
            position(fieldsOf { field("plain", "b"); field("styled") { bold("b") } })
        }.types
        val kinds = types.of(WorkType).let { type -> type.addedNames().associateWith { type.field(it).kind } }

        assertEquals(
            mapOf("plain" to FieldKind.Text, "styled" to FieldKind.StyledText, "parts" to FieldKind.Text),
            kinds,
        )
    }

    @Test
    fun `a label is made of the name unless it is set`() {
        val labels = mapOf("venue" to "Venue", "teamSize" to "Team size", "credentialID" to "Credential ID")
        labels.forEach { (name, label) -> assertEquals(label, fieldsOf(name to "x").single().label) }
        assertEquals("Leute", fieldsOf { field("teamSize", "8", label = "Leute") }.single().label)
        assertFails("Section \"jobs\", entry 1, field \"a\": \"detail\" needs the field \"label\", but it is empty") {
            position(fieldsOf { field("a", "x", label = " ") })
        }
    }

    @Test
    fun `line breaks in a plain text are spaces`() {
        val field = fieldsOf(
            "note" to """
                Two
                lines
            """,
        ).single()
        assertEquals(fieldsOf("note" to "Two lines").single(), field)
    }

    @Test
    fun `a field needs a safe name that is not used yet`() {
        val rule = "It has to start with a lowercase letter and contain only letters and digits"
        for (name in listOf("", "Team", "team.size", "a:b", "team size", "team_size", "8a", "größe", "a}b", "a\nb")) {
            assertFails("Section \"jobs\", entry 1: \"$name\" cannot be the name of a field. $rule") {
                position(fieldsOf(name to "8"))
            }
        }
        for (name in listOf("document", "section", "sections", "contact", "contacts", "objects", "detail")) {
            val message = "\"$name\" cannot be the name of a field, because templates use it for something else"
            assertFails("Section \"jobs\", entry 1: $message") { position(fieldsOf(name to "8")) }
            assertFails("Section \"talks\", entry 1: $message") { talks { field("title", "A"); field(name, "B") } }
        }
        for (name in listOf("role", "details")) {
            assertFails(
                "Section \"jobs\", entry 1: \"work\" already has the field \"$name\". " +
                    "Set it with the parameters of the entry, or choose another name",
            ) { position(fieldsOf(name to "8")) }
        }
        for (name in listOf("tags", "description", "details")) {
            assertFails(
                "Section \"talks\", entry 1: \"talk\" already has the field \"$name\". " +
                    "Set it with description { … } or tags(…), or choose another name",
            ) { talks { field("title", "A"); field(name, "B") } }
        }
        assertFails("Section \"talks\", entry 1 has the field \"title\" twice") {
            talks { field("title", "A"); field("title", "B") }
        }
    }

    @Test
    fun `mistakes are found in every type of entry`() {
        val fields = fieldsOf("a.b" to "x")
        val entries = listOf<CvBuilder.() -> Unit>(
            { position(fields) },
            { skills("S", "faCode") { entry("A", listOf("a"), fields = fields) } },
            { projects("P", "faCode") { project("A", Organization("O"), "1", fields = fields) {} } },
            { education("E", "faCode") { entry("1", fields = fields) { +"A" } } },
            { education("E", "faCode") { entry("1", "A", Organization("O"), "", fields = fields) } },
            { references("R", "faCode") { referee("A", "B", Organization("O"), "1", "", fields = fields) } },
            { references("R", "faCode") { referee("A", "B", Organization("O"), "1", fields = fields) {} } },
            // The element is not shown anywhere, but a template would still see its fields.
            { position(fields, RenderScope.except(*RenderTarget.entries.toTypedArray())) },
        )
        entries.forEach { entry ->
            val error = assertFailsWith<IllegalArgumentException> { namedCv(entry) }
            assertEquals(true, error.message?.contains("entry 1: \"a.b\" cannot be the name of a field"), error.message)
        }
    }

    @Test
    fun `a type needs a safe name that is not used yet`() {
        for (type in listOf("", "Talk", "my-talk", "../talk", "a:b")) {
            assertFails(
                "Section \"talks\": \"$type\" cannot be the name of a type. " +
                    "It has to start with a lowercase letter and contain only letters and digits",
            ) { talks(type) { field("title", "A") } }
        }
        val used = CvContract.objectTypes.map { it.typeName } + CvContract.sectionKinds.map { it.typeName } +
            listOf("document", "section", "contact", "detail", "default") +
            // Files such as objects/work.html are the same for some file systems.
            listOf("woRk", "deFault")
        for (type in used) {
            assertFails(
                "Section \"talks\": \"$type\" cannot be the name of a type, because cv-dsl uses it for something else",
            ) { talks(type) { field("title", "A") } }
        }
    }

    @Test
    fun `two types cannot differ only in case`() {
        val names = "\"techTalk\" and \"techtalk\""
        assertFails("The types $names differ only in case. Use one name for both, or another one") {
            for (type in listOf("techTalk", "award", "techtalk")) {
                objects("Talks", "faMicrophone", id = type, type = type) { item { field("title", "A") } }
            }
        }
    }

    @Test
    fun `a field can have the name of a field of another type`() {
        val talk = document { talks { field("title", "A"); field("role", "Speaker"); field("firstName", "Ada") } }
            .sections.single().objects.single()
        assertEquals("Speaker", talk.text("role"))
        assertEquals(listOf("role: Role", "firstName: First name"), talk.details())
    }

    @Test
    fun `an entry needs a title, and some fields cannot have styles`() {
        assertFails("Section \"talks\", entry 1: \"talk\" needs the field \"title\", but it is empty") {
            talks { field("venue", "Main hall") }
        }
        for (name in listOf("title", "dates", "url")) {
            assertFails(
                "Section \"talks\", entry 1: the field \"$name\" is plain text, so it cannot have styles or links",
            ) { talks { field(name) { bold("A") } } }
        }
    }

    private fun document(content: CvBuilder.() -> Unit) = namedCv(content).toDocument(RenderTarget.WEB)

    private fun CvBuilder.position(fields: List<CustomField>, scope: RenderScope = RenderScope.all) =
        experience("Jobs", "faSuitcase", id = "jobs") {
            work("Engineer", Organization("Acme"), "", "2020", scope = scope, fields = fields) {}
        }

    private fun CvBuilder.talks(
        type: String = "talk",
        scope: RenderScope = RenderScope.all,
        content: ItemBuilder.() -> Unit,
    ) = objects("Talks", "faMicrophone", id = "talks", type = type) { item(scope, block = content) }

    private fun ContractObject.text(field: String): Any? = when (val declared = type.field(field)) {
        is RequiredField<*> -> get(declared)
        is OptionalField<*> -> get(declared)
    }

    /** The name and the label of all fields that the CV adds. */
    private fun ContractObject.details(): List<String> = (type.base.field("details") as OptionalField<*>)
        .let { get(it) as List<*> }.filterIsInstance<ContractObject>()
        .map { "${it[DetailType.name]}: ${it[DetailType.label]}" }

    private fun ObjectType.addedNames() = (fields - base.fields.toSet()).map { it.name }

    private fun assertFails(message: String, content: CvBuilder.() -> Unit) {
        val error = assertFailsWith<IllegalArgumentException>(message) { namedCv(content) }
        assertEquals(message, error.message)
    }
}
