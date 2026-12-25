package cv.contract

import cv.model.CustomItem
import cv.model.CustomSection
import cv.model.Cv
import cv.model.EducationEntry
import cv.model.EducationSection
import cv.model.PageFit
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
 * @property sections Sections in the order of the DSL, except empty ones. A template can place them elsewhere.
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
 * @property entries The content, all of the same type and at least one.
 * @property pageFit Where the whole section must land in the PDF.
 * @property pageBreaks Where the PDF can continue on the next page, for a section that stays together otherwise:
 *   after that many [entries].
 */
internal class ContractSection(
    val fields: ContractObject,
    val entries: List<ContractEntry>,
    val pageFit: PageFit,
    val pageBreaks: Set<Int> = emptySet(),
) {
    /** Unique name in the CV. */
    val id: String get() = fields[SectionType.id]

    /** A [SectionKind.typeName], or the type of the [objects] if the CV defines it. */
    val type: String get() = fields[SectionType.type]

    /** The objects of the [entries]. */
    val objects: List<ContractObject> get() = entries.map { it.content }
}

/** An object of a section, and where it must land in the PDF. Templates get only the [content]. */
internal class ContractEntry(val content: ContractObject, val pageFit: PageFit)

/**
 * Turns the elements of this CV that [target] shows into objects of the contract.
 * A section without any of them is left out, so no output has a title without a content.
 */
internal fun Cv.toDocument(target: RenderTarget): CvDocument {
    val types = CvTypes.of(this)
    return CvDocument(
        fields = documentFields(),
        contacts = social
            .mapIndexed { index, row -> row.toContacts(target, "Header, row ${index + 1}") }
            .filter { it.isNotEmpty() },
        sections = sections.filter { it.scope.includes(target) }
            .map { it.toContractSection(types, target) }
            .filter { it.entries.isNotEmpty() },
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
    mapIndexedNotNull { index, contact ->
        if (contact.scope.includes(target)) contact.toContact("$place, contact ${index + 1}") else null
    }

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

private fun Section.toEntries(types: CvTypes, target: RenderTarget): List<ContractEntry> {
    val visible = VisibleEntries(target, place)
    return when (this) {
        is SummarySection -> summaryEntry()
        is WorksSection -> visible.of(works, Work::scope, Work::pageFit) { toObject(it, types) }
        is SkillsSection -> visible.of(entries, SkillEntry::scope, SkillEntry::pageFit) { toObject(it, types) }
        is ProjectsSection -> visible.of(projects, Project::scope, Project::pageFit) { toObject(it, types) }
        is EducationSection ->
            visible.of(entries, EducationEntry::scope, EducationEntry::pageFit) { toObject(it, types) }
        is ReferencesSection -> visible.of(referees, Referee::scope, Referee::pageFit) { toObject(it, types, target) }
        is CustomSection -> visible.of(items, CustomItem::scope, CustomItem::pageFit) { toObject(it, types.own(type)) }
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
    val pageBreaks = when (this) {
        is SkillsSection -> pageBreaks.between(entries.map { it.scope.includes(target) })
        else -> emptySet()
    }
    return ContractSection(fields, toEntries(types, target), pageFit, pageBreaks)
}

/** How error messages name this section. */
internal val Section.place: String get() = "Section \"$id\""

/** Converts the entries of the section at [place] that [target] shows. */
private class VisibleEntries(private val target: RenderTarget, private val place: String) {
    /** Each entry gets its place for error messages: its number in the DSL, which counts hidden entries too. */
    fun <E> of(
        entries: List<E>,
        scope: (E) -> RenderScope,
        pageFit: (E) -> PageFit,
        convert: E.(String) -> ContractObject,
    ): List<ContractEntry> = entries.mapIndexedNotNull { index, entry ->
        if (!scope(entry).includes(target)) return@mapIndexedNotNull null
        ContractEntry(entry.convert("$place, entry ${index + 1}"), pageFit(entry))
    }
}

/** The text of a summary is its only entry, so the page rule of the section applies to it. */
private fun SummarySection.summaryEntry(): List<ContractEntry> {
    if (FieldKind.Blocks.isEmpty(text)) return emptyList()
    val summary = ContractObject.of(SummaryType, place) { it[SummaryType.description] = text }
    return listOf(ContractEntry(summary, PageFit.Anywhere))
}
