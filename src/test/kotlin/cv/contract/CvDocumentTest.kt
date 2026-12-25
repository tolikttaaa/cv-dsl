package cv.contract

import cv.contract.check.ContractSamples
import cv.dsl.DescriptionBuilder
import cv.dsl.cv
import cv.dsl.plainText
import cv.model.Cv
import cv.model.EducationEntry
import cv.model.EducationSection
import cv.model.Organization
import cv.model.RenderScope
import cv.model.RenderTarget
import cv.model.SkillEntry
import cv.testing.namedCv
import cv.testing.sampleCv
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** The DSL side of the contract. */
class CvDocumentTest {
    @Test
    fun `the complete sample has every type with every field`() {
        val fields = ContractSamples.complete.presentFields()
        assertEquals(allTypes, fields.keys)
        fields.forEach { (type, present) -> assertEquals(type.fields.toSet(), present, "Fields of $type") }
    }

    @Test
    fun `the minimal sample has every type with the required fields only`() {
        val fields = ContractSamples.minimal.presentFields()
        assertEquals(allTypes, fields.keys)
        fields.forEach { (type, present) ->
            assertEquals(type.fields.filter { it.isRequired }.toSet(), present, "Fields of $type")
        }
    }

    @Test
    fun `sections contain only objects of their type`() {
        val typeOf = SectionKind.entries.associate { it.typeName to it.objectType.typeName } + ("talk" to "talk")
        val sections = ContractSamples.complete.toDocument(RenderTarget.WEB).sections
        assertEquals(typeOf.keys, sections.map { it.type }.toSet())
        for (section in sections) {
            assertEquals(setOf(typeOf[section.type]), section.objects.map { it.type.typeName }.toSet())
        }
    }

    @Test
    fun `the title depends on the target`() {
        fun title(target: RenderTarget) = sampleCv.toDocument(target).sections.first().fields[SectionType.title]

        assertEquals("Summary", title(RenderTarget.PDF))
        assertEquals("About", title(RenderTarget.WEB))
        assertEquals("About", title(RenderTarget.MARKDOWN))
    }

    @Test
    fun `hidden elements are not part of the document`() {
        val scoped = namedCv {
            social { row { phone("+44", RenderScope.only(RenderTarget.PDF)) } }
            skills("Skills", "faCode") {
                entry("Everywhere", listOf("A"))
                entry("PDF only", listOf("B"), RenderScope.only(RenderTarget.PDF))
            }
        }

        val web = scoped.toDocument(RenderTarget.WEB)
        assertEquals(emptyList(), web.contacts)
        assertEquals(listOf("Everywhere"), web.sections.single().objects.map { it[SkillType.category] })
        assertEquals(1, scoped.toDocument(RenderTarget.PDF).contacts.size)
    }

    @Test
    fun `own sections and their entries can be hidden`() {
        val pdfOnly = RenderScope.only(RenderTarget.PDF)
        val scoped = namedCv {
            objects("Talks", "faMicrophone", id = "talks", type = "talk") {
                item { field("title", "Everywhere") }
                item(pdfOnly) { field("title", "PDF only") }
            }
            objects("Awards", "faAward", id = "awards", type = "award", scope = pdfOnly) {
                item { field("title", "Award") }
            }
        }
        val pdf = listOf(listOf("Everywhere", "PDF only"), listOf("Award"))

        for ((target, titles) in mapOf(RenderTarget.PDF to pdf, RenderTarget.WEB to listOf(listOf("Everywhere")))) {
            val sections = scoped.toDocument(target).sections
            assertEquals(titles, sections.map { section -> section.objects.map { it[ItemType.title] } })
        }
    }

    @Test
    fun `contacts have a kind, a text and a link`() {
        val contacts = ContractSamples.complete.toDocument(RenderTarget.PDF).contacts

        assertEquals(listOf(listOf("phone", "email", "address"), listOf("telegram", "linkedin", "leetcode", "github")),
            contacts.map { row -> row.map { it[ContactType.kind] } })
        contacts.flatten().forEach { assertContains(ContactType.kind.description, "`${it[ContactType.kind]}`") }
        val linkedin = contacts[1][1]
        assertEquals("linkedin.com/in/ada-lovelace", linkedin[ContactType.text])
        assertEquals("https://www.linkedin.com/in/ada-lovelace", linkedin[ContactType.url])
        assertNull(contacts[0][0][ContactType.url])
    }

    @Test
    fun `a structured education entry keeps its parts`() {
        val section = sampleCv.toDocument(RenderTarget.PDF).sections.single { it.id == "education" }
        val (structured, freeForm) = section.objects

        assertEquals(plainText("Private study"), structured[EducationType.degree])
        assertEquals("University of London", structured[EducationType.institution]?.name)
        assertEquals("London", structured[EducationType.location])
        assertEquals(plainText("Advanced mathematics with Augustus De Morgan"), freeForm[EducationType.degree])
        assertEquals(setOf<Field<*>>(EducationType.dates, EducationType.degree), freeForm.presentFields)
    }

    @Test
    fun `a changed education entry is the same in every format`() {
        val changed = sampleCv.sections.filterIsInstance<EducationSection>().single().entries.first()
            .copy(degree = plainText("Public"), institution = null, location = "")

        assertEquals(plainText("Public"), changed.description)
        val fields = changed.toObject("Entry").presentFields
        assertEquals(setOf<Field<*>>(EducationType.dates, EducationType.degree), fields)
    }

    @Test
    fun `values are normalized`() {
        val skill = SkillEntry(" Technical\n skills ", listOf("Java", " ", "Kotlin\n- DSL")).toObject("Entry")
        assertEquals("Technical skills", skill[SkillType.category])
        assertEquals(listOf("Java", "Kotlin - DSL"), skill[SkillType.skills])

        val school = Organization("First\nInstitute", url = "")
        val education = EducationEntry("2000", plainText("BSc"), school, "North\n- South").toObject("Entry")
        assertEquals(Organization("First Institute"), education[EducationType.institution])
        assertEquals("North - South", education[EducationType.location])
    }

    @Test
    fun `a referee has the contacts that the target shows`() {
        val document = namedCv {
            references("References", "faQuoteLeft") {
                referee("Charles Babbage", "Inventor", Organization("Engines"), "1833") {
                    email("charles@example.com")
                    phone("+44", RenderScope.only(RenderTarget.PDF))
                }
                referee("Mary Somerville", "Writer", Organization("Engines"), "1834", email = "")
            }
        }
        fun contacts(target: RenderTarget) = document.toDocument(target).sections.single().objects.map { referee ->
            referee[RefereeType.contacts]?.map { it[ContactType.kind] to it[ContactType.text] }
        }

        val email = "email" to "charles@example.com"
        assertEquals(listOf(listOf(email, "phone" to "+44"), null), contacts(RenderTarget.PDF))
        assertEquals(listOf(listOf(email), null), contacts(RenderTarget.WEB))
    }

    @Test
    fun `a section without visible entries is not part of the document`() {
        val webOnly = RenderScope.only(RenderTarget.WEB)
        val document = namedCv {
            summary("Summary", "faUser") { paragraph(" "); bullets { item("") } }
            experience("Jobs", "faSuitcase", id = "jobs") {}
            skills("Skills", "faCode") { entry("Web only", listOf("A"), webOnly) }
            projects("Projects", "faLaptop") {}
            education("Education", "faGraduationCap") {}
            references("References", "faQuoteLeft") {}
            objects("Talks", "faMicrophone", id = "talks", type = "talk") {}
            objects("Awards", "faAward", id = "awards", type = "award") { item { field("title", "A") } }
        }
        assertEquals(listOf("awards"), document.toDocument(RenderTarget.PDF).sections.map { it.id })
        assertEquals(listOf("skills", "awards"), document.toDocument(RenderTarget.WEB).sections.map { it.id })
    }

    @Test
    fun `empty parts of a description are not part of the document`() {
        fun description(content: DescriptionBuilder.() -> Unit) =
            namedCv { summary("Summary", "faUser", block = content) }
                .toDocument(RenderTarget.PDF).sections.single().objects.single()[SummaryType.description]

        val filled = description { paragraph("A"); bullets { item("B") }; paragraph("C") }
        val withEmptyParts = description {
            bullets {}
            paragraph("A")
            paragraph(" ")
            bullets { item(" "); item("B"); item("") }
            bullets { item("") }
            paragraph("C")
        }
        assertEquals(filled, withEmptyParts)
    }

    @Test
    fun `building a CV fails when a required field is empty`() {
        val noName = assertFailsWith<IllegalArgumentException> { cv { firstName = "Ada" } }
        assertEquals("CV: \"document\" needs the field \"lastName\", but it is empty", noName.message)

        val noDates = assertFailsWith<IllegalArgumentException> {
            namedCv {
                experience("Experience", "faSuitcase", id = "jobs") {
                    work("First", Organization("Acme"), "", "2020") {}
                    work("Second", Organization("Acme"), "", "") {}
                }
            }
        }
        assertEquals("Section \"jobs\", entry 2: \"work\" needs the field \"dates\", but it is empty", noDates.message)

        val noTitle = assertFailsWith<IllegalArgumentException> {
            namedCv { skills("Skills", "faCode", webTitle = "") { entry("Technical", listOf("A")) } }
        }
        assertEquals(
            "Section \"skills\", webTitle: \"section\" needs the field \"title\", but it is empty",
            noTitle.message,
        )
    }

    @Test
    fun `an error names the place in the DSL, also after hidden elements`() {
        val pdfOnly = RenderScope.only(RenderTarget.PDF)
        val noDates = assertFailsWith<IllegalArgumentException> {
            namedCv {
                experience("Experience", "faSuitcase", id = "jobs") {
                    work("First", Organization("Acme"), "", "2020", scope = pdfOnly) {}
                    work("Second", Organization("Acme"), "", "", scope = RenderScope.only(RenderTarget.WEB)) {}
                }
            }
        }
        assertEquals("Section \"jobs\", entry 2: \"work\" needs the field \"dates\", but it is empty", noDates.message)

        val noHandle = assertFailsWith<IllegalArgumentException> {
            namedCv {
                social {
                    row { phone("+44", scope = pdfOnly) }
                    row {
                        phone("+44", scope = pdfOnly)
                        github("", scope = RenderScope.only(RenderTarget.WEB))
                    }
                }
            }
        }
        assertEquals(
            "Header, row 2, contact 2 (github): \"contact\" needs the field \"text\", but it is empty",
            noHandle.message,
        )

        val noEmail = assertFailsWith<IllegalArgumentException> {
            namedCv {
                references("References", "faQuoteLeft") {
                    referee("Charles Babbage", "Inventor", Organization("Engines"), "1833") { phone("+44") }
                    referee("Mary Somerville", "Writer", Organization("Engines"), "1834") { email(" ") }
                }
            }
        }
        assertEquals(
            "Section \"references\", entry 2, contact 1 (email): \"contact\" needs the field \"text\", but it is empty",
            noEmail.message,
        )
    }

    private val allTypes = CvContract.objectTypes.toSet() + DocumentType + ContactType + SectionType

    /** The fields of the contract that at least one object of each type has. */
    private fun Cv.presentFields(): Map<ObjectType, Set<Field<*>>> {
        val document = toDocument(RenderTarget.PDF)
        val objects = document.contacts.flatten() + document.fields +
            document.sections.flatMap { it.objects + it.fields }
        return objects.groupBy({ it.type.base }, { it.presentFields })
            .mapValues { (type, fields) -> fields.flatten().intersect(type.fields.toSet()) }
    }
}
