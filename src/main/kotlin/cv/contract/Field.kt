package cv.contract

import cv.model.Bold
import cv.model.Bullets
import cv.model.Colored
import cv.model.Description
import cv.model.Inline
import cv.model.Italic
import cv.model.Link
import cv.model.NoWrap
import cv.model.Organization
import cv.model.Paragraph
import cv.model.Plain
import cv.model.RichText
import cv.model.plainText

/**
 * What a field holds. The kind decides how cv-dsl writes a value for a
 * template: a template never escapes or formats values itself.
 *
 * @param V Kotlin type of the values.
 * @property name Name used in the documentation.
 * @property description What a template receives.
 */
sealed class FieldKind<V : Any>(val name: String, val description: String) {
    /** The form in which templates get [value]. */
    internal open fun normalize(value: V): V = value

    /** Writes [value] in one output format. */
    internal abstract fun write(value: V, format: ValueFormat): String

    /** Writes the items of a list one by one, so a template can repeat a layout for each. Other values are one item. */
    internal open fun writeItems(value: V, format: ValueFormat): List<WrittenItem> =
        listOf(WrittenItem(write(value, format)))

    /** An empty value is the same as no value. */
    internal abstract fun isEmpty(value: V): Boolean

    /** Reads a value that the CV gives as text, or returns `null` if this kind cannot hold [text]. */
    internal open fun of(text: RichText): V? = null

    /** Plain text. */
    data object Text : FieldKind<String>("text", "Plain text on one line, escaped for the output format.") {
        override fun normalize(value: String) = value.replace(whitespace, " ").trim()

        override fun write(value: String, format: ValueFormat) = format.text(value)

        override fun isEmpty(value: String) = value.isBlank()

        override fun of(text: RichText) = text.plainText
    }

    /** One run of styled text. */
    data object StyledText : FieldKind<RichText>(
        "rich text",
        "One run of text with links and styles such as bold.",
    ) {
        override fun write(value: RichText, format: ValueFormat) = format.styledText(value)

        override fun isEmpty(value: RichText) = value.inlines.all { it.isBlank() }

        override fun of(text: RichText) = text
    }

    /** Paragraphs and bullet lists. */
    data object Blocks : FieldKind<Description>(
        "blocks",
        "Paragraphs and bullet lists of rich text. None of them is empty.",
    ) {
        /** Without the parts that a loop in the CV left empty. LaTeX does not even accept an empty list. */
        override fun normalize(value: Description): Description {
            val blocks = value.blocks.map { block ->
                when (block) {
                    is Paragraph -> block.takeUnless { StyledText.isEmpty(it.text) }
                    is Bullets -> normalize(block).takeUnless { it.items.isEmpty() }
                }
            }
            return Description(blocks.filterNotNull(), value.pageBreaks.between(blocks.map { it != null }))
        }

        private fun normalize(list: Bullets) = Bullets(
            items = list.items.filterNot(StyledText::isEmpty),
            pageBreaks = list.pageBreaks.between(list.items.map { !StyledText.isEmpty(it) }),
        )

        override fun write(value: Description, format: ValueFormat) = format.blocks(value)

        override fun isEmpty(value: Description) = normalize(value).blocks.isEmpty()
    }

    /** An organization. */
    data object OrganizationName : FieldKind<Organization>(
        "organization",
        "Name of an organization as rich text: linked if it has a URL, and followed by the code host if it is a " +
            "repository.",
    ) {
        override fun normalize(value: Organization) =
            value.copy(name = Text.normalize(value.name), url = value.url?.takeUnless(Url::isEmpty))

        override fun write(value: Organization, format: ValueFormat) = format.organization(value)

        override fun isEmpty(value: Organization) = value.name.isBlank()
    }

    /** Several plain texts. */
    data object TextList : FieldKind<List<String>>("list", "Several plain texts, in order. None of them is empty.") {
        override fun normalize(value: List<String>) = value.map(Text::normalize).filterNot(Text::isEmpty)

        override fun write(value: List<String>, format: ValueFormat) = format.textList(value)

        override fun writeItems(value: List<String>, format: ValueFormat) = value.map { WrittenItem(format.text(it)) }

        override fun isEmpty(value: List<String>) = value.all(Text::isEmpty)
    }

    /**
     * Several objects.
     *
     * @property type Type of all of them.
     */
    sealed class ObjectList(name: String, val type: ObjectType) :
        FieldKind<List<ContractObject>>(name, "Several `$type` objects, in order.") {
        override fun write(value: List<ContractObject>, format: ValueFormat) = format.objects(type, value)

        override fun writeItems(value: List<ContractObject>, format: ValueFormat) =
            value.map { WrittenItem(format.objects(type, listOf(it)), it) }

        override fun isEmpty(value: List<ContractObject>) = value.isEmpty()
    }

    /** Several objects of the type [ContactType]. */
    data object ContactList : ObjectList("contacts", ContactType)

    /** Several objects of the type [DetailType]. */
    data object DetailList : ObjectList("details", DetailType)

    /** Address of a link. */
    data object Url : FieldKind<String>("URL", "Address of a link, not meant to be shown.") {
        override fun write(value: String, format: ValueFormat) = format.url(value)

        override fun isEmpty(value: String) = value.isBlank()

        override fun of(text: RichText) = text.plainText
    }

    /** Path of an image. */
    data object File : FieldKind<String>("file", "Path of a file, relative to the generated document.") {
        override fun write(value: String, format: ValueFormat) = format.file(value)

        override fun isEmpty(value: String) = value.isBlank()
    }

    /** Icon name. */
    data object Icon : FieldKind<String>(
        "icon",
        "Font Awesome icon, named like its LaTeX command, for example `faCode`.",
    ) {
        override fun write(value: String, format: ValueFormat) = format.icon(value)

        override fun isEmpty(value: String) = value.isBlank()
    }
}

/**
 * One named field of an [ObjectType].
 *
 * @property name Name in every output format.
 * @property kind What the field holds.
 * @property description What the field means.
 */
sealed class Field<V : Any>(val name: String, val kind: FieldKind<V>, val description: String) {
    /** Whether every object has a value for this field. Templates must expect other fields to be missing. */
    abstract val isRequired: Boolean

    override fun toString(): String = name
}

/** A field that every object of its type has. */
class RequiredField<V : Any> internal constructor(name: String, kind: FieldKind<V>, description: String) :
    Field<V>(name, kind, description) {
    override val isRequired: Boolean get() = true
}

/** A field that can be missing. */
class OptionalField<V : Any> internal constructor(name: String, kind: FieldKind<V>, description: String) :
    Field<V>(name, kind, description) {
    override val isRequired: Boolean get() = false
}

/**
 * One item of a field in an output format.
 *
 * @property text The written item.
 * @property element The item itself if it is an object, so a template can use its fields.
 */
internal class WrittenItem(val text: String, val element: ContractObject? = null)

private val whitespace = Regex("\\s+")

private fun Inline.isBlank(): Boolean = when (this) {
    is Plain -> text.isBlank()
    is Bold -> content.all { it.isBlank() }
    is Italic -> content.all { it.isBlank() }
    is Colored -> content.all { it.isBlank() }
    is Link -> content.all { it.isBlank() }
    is NoWrap -> content.all { it.isBlank() }
}
