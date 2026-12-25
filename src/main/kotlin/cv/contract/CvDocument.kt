package cv.contract

import cv.model.CustomItem
import cv.model.CustomSection
import cv.model.Cv
import cv.model.EducationEntry
import cv.model.EducationSection
import cv.model.Project
import cv.model.ProjectsSection
import cv.model.Referee
import cv.model.ReferencesSection
import cv.model.RenderScope
import cv.model.RenderTarget
import cv.model.Section
import cv.model.SkillEntry
import cv.model.SkillsSection
import cv.model.Social
import cv.model.SummarySection
import cv.model.Work
import cv.model.WorksSection

/**
 * A CV as the contract describes it. This is everything that a template gets.
 *
 * @property fields The [DocumentType] object.
 * @property contacts [ContactType] objects in the rows of the DSL. A template can ignore the rows.
 * @property sections Sections in the order of the DSL. A template can place them elsewhere.
 * @property types Types of the objects in the sections.
 */
internal class CvDocument(
    val fields: ContractObject,
    val contacts: List<List<ContractObject>>,
    val sections: List<ContractSection>,
    val types: CvTypes,
)

/**
 * One section of a [CvDocument].
 *
 * @property fields The [SectionType] object.
 * @property objects The content, all of the same type.
 */
internal class ContractSection(val fields: ContractObject, val objects: List<ContractObject>) {
    /** Unique name in the CV. */
    val id: String get() = fields[SectionType.id]

    /** A [SectionKind.typeName], or the type of the [objects] if the CV defines it. */
    val type: String get() = fields[SectionType.type]
}

/** Turns the elements of this CV that [target] shows into objects of the contract. */
internal fun Cv.toDocument(target: RenderTarget): CvDocument {
    val types = CvTypes.of(this)
    return CvDocument(
        fields = documentFields(),
        contacts = social
            .mapIndexed { index, row -> row.toContacts(target, "Header, row ${index + 1}") }
            .filter { it.isNotEmpty() },
        sections = sections.filter { it.scope.includes(target) }.map { it.toContractSection(types, target) },
        types = types,
    )
}

/** Fails if an element that is shown anywhere lacks a required field. */
internal fun Cv.requireContract() {
    RenderTarget.entries.forEach { toDocument(it) }
}

private fun Cv.documentFields() = ContractObject.of(DocumentType, "CV") {
    it[DocumentType.firstName] = firstName
    it[DocumentType.lastName] = lastName
    it[DocumentType.tagline] = tagline
    it[DocumentType.photo] = photo?.file
    it[DocumentType.footer] = footerText
    it[DocumentType.language] = LANGUAGE
}

/** The model has no language yet; all fixed texts of the templates are English. */
private const val LANGUAGE = "en"

/** Turns the contacts that [target] shows into objects of the contract. [place] is the owner of the contacts. */
internal fun List<Social>.toContacts(target: RenderTarget, place: String): List<ContractObject> =
    convertVisible(target, "$place, contact", Social::scope, Social::toContact)

/** Turns this contact into an object of the contract. */
internal fun Social.toContact(place: String = "Contact"): ContractObject = when (this) {
    is Social.Phone -> contact(place, "phone", number)
    is Social.Telegram -> contact(place, "telegram", handle, "t.me/", "https://t.me/")
    is Social.Email -> contact(place, "email", address, urlPrefix = "mailto:")
    is Social.LinkedIn -> contact(place, "linkedin", handle, "linkedin.com/in/", "https://www.linkedin.com/in/")
    is Social.LeetCode -> contact(place, "leetcode", handle, "leetcode.com/u/", "https://leetcode.com/u/")
    is Social.GitHub -> contact(place, "github", handle, "github.com/", "https://github.com/")
    is Social.Address -> contact(place, "address", text)
}

private fun contact(place: String, kind: String, value: String, textPrefix: String = "", urlPrefix: String? = null) =
    ContractObject.of(ContactType, "$place ($kind)") {
        it[ContactType.kind] = kind
        it[ContactType.text] = if (value.isBlank()) null else textPrefix + value
        it[ContactType.url] = urlPrefix?.plus(value)
    }

/** The value of [SectionType.type]. */
private val Section.typeName: String
    get() = when (this) {
        is SummarySection -> SectionKind.SUMMARY.typeName
        is WorksSection -> SectionKind.WORKS.typeName
        is SkillsSection -> SectionKind.SKILLS.typeName
        is ProjectsSection -> SectionKind.PROJECTS.typeName
        is EducationSection -> SectionKind.EDUCATION.typeName
        is ReferencesSection -> SectionKind.REFERENCES.typeName
        is CustomSection -> type
    }

private fun Section.toObjects(types: CvTypes, target: RenderTarget): List<ContractObject> {
    val entry = "$place, entry"
    return when (this) {
        is SummarySection -> summaryObjects()
        is WorksSection -> works.convertVisible(target, entry, Work::scope) { toObject(it, types) }
        is SkillsSection -> entries.convertVisible(target, entry, SkillEntry::scope) { toObject(it, types) }
        is ProjectsSection -> projects.convertVisible(target, entry, Project::scope) { toObject(it, types) }
        is EducationSection -> entries.convertVisible(target, entry, EducationEntry::scope) { toObject(it, types) }
        is ReferencesSection -> referees.convertVisible(target, entry, Referee::scope) { toObject(it, types, target) }
        is CustomSection -> items.convertVisible(target, entry, CustomItem::scope) { toObject(it, types.own(type)) }
    }
}

private fun Section.toContractSection(types: CvTypes, target: RenderTarget): ContractSection {
    val shownTitle = if (target == RenderTarget.PDF) title else webTitle
    // The DSL has two properties for the title. The message has to name the one that is empty.
    val titlePlace = if (shownTitle.isBlank() && title.isNotBlank()) "$place, webTitle" else place
    val fields = ContractObject.of(SectionType, titlePlace) {
        it[SectionType.id] = id
        it[SectionType.type] = typeName
        it[SectionType.title] = shownTitle
        it[SectionType.icon] = icon
    }
    return ContractSection(fields, toObjects(types, target))
}

/** How error messages name this section. */
internal val Section.place: String get() = "Section \"$id\""

/**
 * Converts the elements that [target] shows. Each one gets its place for error
 * messages: [label] and its number in the DSL, which counts hidden elements too.
 */
private fun <E> List<E>.convertVisible(
    target: RenderTarget,
    label: String,
    scope: (E) -> RenderScope,
    convert: E.(String) -> ContractObject,
): List<ContractObject> = mapIndexedNotNull { index, element ->
    if (scope(element).includes(target)) element.convert("$label ${index + 1}") else null
}

/** A summary without a text stays valid: on the web page, it still shows the name and the contacts. */
private fun SummarySection.summaryObjects(): List<ContractObject> =
    if (FieldKind.Blocks.isEmpty(text)) {
        emptyList()
    } else {
        listOf(ContractObject.of(SummaryType, place) { it[SummaryType.description] = text })
    }
