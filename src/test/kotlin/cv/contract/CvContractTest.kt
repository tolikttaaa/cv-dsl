package cv.contract

import cv.model.Bold
import cv.model.Bullets
import cv.model.Description
import cv.model.Link
import cv.model.Organization
import cv.model.Paragraph
import cv.model.Plain
import cv.model.RichText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class CvContractTest {
    private val allTypes = listOf(DocumentType, ContactType, SectionType, DetailType) + CvContract.objectTypes

    @Test
    fun `every kind of section has its own object type, and one is for the types of a CV`() {
        assertEquals(
            listOf("summary", "work", "skill", "project", "education", "referee", "item"),
            CvContract.objectTypes.map { it.typeName },
        )
        assertEquals(CvContract.objectTypes - ItemType, CvContract.sectionKinds.map { it.objectType })
    }

    @Test
    fun `names are unique and safe in every format`() {
        val name = Regex("[a-z][A-Za-z]*")
        allTypes.forEach { type ->
            assertTrue(type.typeName.matches(name), type.typeName)
            type.fields.forEach { assertTrue(it.name.matches(name), "$type.$it") }
            assertEquals(type.fields.size, type.fields.distinctBy { it.name }.size, "Fields of $type")
        }
        assertEquals(allTypes.size, allTypes.distinctBy { it.typeName }.size)
    }

    @Test
    fun `an unknown field name fails with the names that exist`() {
        assertSame(SkillType.category, SkillType.field("category"))
        val error = assertFailsWith<IllegalArgumentException> { SkillType.field("categroy") }
        assertEquals("\"skill\" has no field \"categroy\". Its fields are: category, skills, details", error.message)
    }

    @Test
    fun `an object returns its values and drops empty ones`() {
        val skill = work { it[WorkType.location] = " " }

        assertEquals("Mathematician", skill[WorkType.role])
        assertNull(skill[WorkType.location])
        assertNull(skill[WorkType.tags])
        assertEquals(setOf<Field<*>>(WorkType.role, WorkType.company, WorkType.dates), skill.presentFields)
    }

    @Test
    fun `a missing required field fails with its place and name`() {
        val error = assertFailsWith<IllegalArgumentException> { work { it[WorkType.dates] = "" } }
        assertEquals("Entry 1: \"work\" needs the field \"dates\", but it is empty", error.message)
    }

    @Test
    fun `a field of another type is rejected`() {
        val written = assertFailsWith<IllegalArgumentException> { work { it[SkillType.category] = "Technical" } }
        assertContains(written.message.orEmpty(), "\"work\" has no field \"category\"")

        val read = assertFailsWith<IllegalArgumentException> { work {}[ProjectType.dates] }
        assertContains(read.message.orEmpty(), "\"work\" does not have this field \"dates\"")
    }

    @Test
    fun `values without visible content are empty`() {
        val blank = RichText(listOf(Plain(" "), Bold(listOf(Link("https://example.com", emptyList())))))
        val text = RichText(listOf(Plain("text")))

        assertTrue(FieldKind.StyledText.isEmpty(blank))
        assertFalse(FieldKind.StyledText.isEmpty(text))
        assertTrue(FieldKind.Blocks.isEmpty(Description(listOf(Paragraph(blank), Bullets(listOf(blank))))))
        assertFalse(FieldKind.Blocks.isEmpty(Description(listOf(Paragraph(blank), Bullets(listOf(text))))))
        assertTrue(FieldKind.TextList.isEmpty(listOf("", " ")))
        assertFalse(FieldKind.TextList.isEmpty(listOf("", "a")))
        assertTrue(FieldKind.OrganizationName.isEmpty(Organization("", "https://example.com")))
    }

    /** A valid position, changed by [change]. */
    private fun work(change: (ContractObject.Values) -> Unit) = ContractObject.of(WorkType, "Entry 1") {
        it[WorkType.role] = "Mathematician"
        it[WorkType.company] = Organization("Analytical Engines")
        it[WorkType.dates] = "1842"
        change(it)
    }
}
