package cv.contract

import cv.model.CustomField
import cv.model.CustomSection
import cv.model.Cv
import cv.model.EducationSection
import cv.model.ProjectsSection
import cv.model.ReferencesSection
import cv.model.Section
import cv.model.SkillsSection
import cv.model.SummarySection
import cv.model.WorksSection
import cv.model.plainText

/**
 * The object types of one CV: the types of the [CvContract], some of them with
 * fields that the CV adds, and the types that the CV defines itself.
 */
internal class CvTypes private constructor(private val extended: Map<String, ExtendedType>) {
    /** The types that the CV defines itself. */
    val own: List<ObjectType> = extended.values.filter { it.isOwn }

    /** All types of objects that a section can contain. */
    val all: List<ObjectType> = CvContract.objectTypes.map(::of) + own

    /** The [type] of the contract with the fields that this CV adds. */
    fun of(type: ObjectType): ObjectType = extended[type.typeName] ?: type

    /** The type that this CV calls [name]. */
    fun own(name: String): ObjectType = extended.getValue(name)

    companion object {
        /** The types of a CV that adds nothing. */
        val contract = CvTypes(emptyMap())

        /**
         * Finds the types of [cv]. All elements count, also those that some
         * targets do not show, so a template gets the same names everywhere.
         * Fails if a type or a field has a name that it cannot have.
         */
        fun of(cv: Cv): CvTypes {
            val additions = cv.sections.mapNotNull { it.addition() }.groupBy { it.typeName }
            requireDistinctFiles(additions.keys)
            val types = additions.mapValues { (name, sameType) ->
                val fields = sameType.flatMap { it.addedFields() }.groupBy { it.name }
                ExtendedType(name, sameType.first().base, fields.map { (field, values) -> addedField(field, values) })
            }
            return CvTypes(types.filterValues { it.isOwn || it.fields != it.base.fields })
        }

        /** A field is plain text unless one of its [values] has a style, so templates can use it in more places. */
        private fun addedField(name: String, values: List<CustomField>): Field<*> {
            val isPlain = values.all { it.value.plainText != null }
            return OptionalField(name, if (isPlain) FieldKind.Text else FieldKind.StyledText, "Added by this CV.")
        }
    }
}

/** What one section of a CV adds to the type of its entries, which is [base] or a new type that extends it. */
private class Addition(
    val typeName: String,
    val base: ObjectType,
    private val place: String,
    private val entries: List<List<CustomField>>,
) {
    /** The fields of all entries that [base] does not have. Fails if a name is not allowed. */
    fun addedFields(): List<CustomField> = entries.flatMapIndexed { index, fields ->
        val entryPlace = "$place, entry ${index + 1}"
        fields.groupBy { it.name }.forEach { (name, sameName) ->
            require(sameName.size == 1) { "$entryPlace has the field \"$name\" twice" }
        }
        val added = fields.filterNot { base == ItemType && it.name in itemFields }
        added.onEach { check(it.name, entryPlace) }
    }

    private fun check(name: String, entryPlace: String) {
        require(name.matches(safeName)) { "$entryPlace: \"$name\" cannot be the name of a field. $NAME_RULE" }
        require(base.fields.none { it.name == name }) {
            val hint = if (base == ItemType) "with description { … } or tags(…)" else "with the parameters of the entry"
            "$entryPlace: \"$typeName\" already has the field \"$name\". Set it $hint, or choose another name"
        }
        require(name !in templateNames) {
            "$entryPlace: \"$name\" cannot be the name of a field, because templates use it for something else"
        }
    }

    private companion object {
        /** The fields of an [ItemType] that the DSL sets by name. */
        val itemFields = listOf(ItemType.title, ItemType.subtitle, ItemType.dates, ItemType.url).map { it.name }
    }
}

private fun Section.addition(): Addition? = when (this) {
    is SummarySection -> null
    is WorksSection -> addition(WorkType, works.map { it.fields })
    is SkillsSection -> addition(SkillType, entries.map { it.fields })
    is ProjectsSection -> addition(ProjectType, projects.map { it.fields })
    is EducationSection -> addition(EducationType, entries.map { it.fields })
    is ReferencesSection -> addition(RefereeType, referees.map { it.fields })
    is CustomSection -> {
        require(type.matches(safeName)) { "$place: \"$type\" cannot be the name of a type. $NAME_RULE" }
        require((usedTypeNames + templateNames).none { it.equals(type, ignoreCase = true) }) {
            "$place: \"$type\" cannot be the name of a type, because cv-dsl uses it for something else"
        }
        Addition(type, ItemType, place, items.map { it.fields })
    }
}

/** Templates have files with the names of the types, and some file systems ignore the case of a name. */
private fun requireDistinctFiles(typeNames: Set<String>) {
    typeNames.groupBy { it.lowercase() }.values.find { it.size > 1 }?.let { same ->
        val names = same.joinToString(" and ") { "\"$it\"" }
        throw IllegalArgumentException("The types $names differ only in case. Use one name for both, or another one")
    }
}

private fun Section.addition(base: ObjectType, entries: List<List<CustomField>>) =
    Addition(base.typeName, base, place, entries)

private val safeName = Regex("[a-z][A-Za-z0-9]*")
private const val NAME_RULE = "It has to start with a lowercase letter and contain only letters and digits"

/** Words that mean something in a template besides the names of types and fields. */
private val templateNames =
    setOf("document", "section", "sections", "contact", "contacts", "objects", "detail", "details")

/** Types of objects and sections. A template has files with these names, and a `default` one for sections. */
private val usedTypeNames =
    (CvContract.objectTypes.map { it.typeName } + CvContract.sectionKinds.map { it.typeName } + "default").toSet()
