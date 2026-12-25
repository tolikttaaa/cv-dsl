package cv.dsl

import cv.model.CustomField
import cv.model.CustomItem
import cv.model.PageFit
import cv.model.RenderScope

/** Builder for fields that a CV adds to an entry of cv-dsl, see [fieldsOf]. */
@CvDsl
class FieldsBuilder {
    internal val fields = mutableListOf<CustomField>()

    /**
     * Adds a plain text. Line breaks in it become spaces.
     *
     * @param name Name that templates use, for example `teamSize`. It starts with
     *   a lowercase letter and contains only letters and digits.
     * @param label What the field is called in the output. By default, it is made
     *   of the name: `teamSize` becomes `Team size`.
     */
    fun field(name: String, value: String, label: String? = null) = field(name, label) { +normalize(value) }

    /** Adds a text with styles or links. */
    fun field(name: String, label: String? = null, value: TextBuilder.() -> Unit) {
        val text = richText(value)
        fields += if (label == null) CustomField(name, text) else CustomField(name, text, label)
    }
}

/**
 * Extra fields for an entry, with names that the entry does not have yet:
 *
 * ```kotlin
 * work(…, fields = fieldsOf("teamSize" to "8")) { … }
 * ```
 *
 * The built-in outputs show them as `Team size: 8`. A template can use them by name.
 */
fun fieldsOf(vararg fields: Pair<String, String>): List<CustomField> =
    fieldsOf { fields.forEach { (name, value) -> field(name, value) } }

/**
 * Extra fields with styles, links or labels of their own:
 *
 * ```kotlin
 * fieldsOf {
 *     field("teamSize", "8", label = "People")
 *     field("product") { link("https://example.com", "Engine") }
 * }
 * ```
 */
fun fieldsOf(fields: FieldsBuilder.() -> Unit): List<CustomField> = FieldsBuilder().apply(fields).fields.toList()

/** Builder for one entry of a section that a CV defines itself. */
@CvDsl
class ItemBuilder {
    private val fields = FieldsBuilder()
    private val description = DescriptionBuilder()
    private val tags = mutableListOf<String>()

    /**
     * Sets a field to a plain text. Every entry needs a `title`. The fields
     * `subtitle`, `dates` and `url` also have a usual place in the output: the
     * title links to the `url`. All others are shown with their [label].
     *
     * @param name Name that templates use. It starts with a lowercase letter and
     *   contains only letters and digits.
     * @param label What the field is called in the output. By default, it is made
     *   of the name: `teamSize` becomes `Team size`.
     */
    fun field(name: String, value: String, label: String? = null) = fields.field(name, value, label)

    /** Sets a field to a text with styles or links. `title`, `dates` and `url` cannot have them. */
    fun field(name: String, label: String? = null, value: TextBuilder.() -> Unit) = fields.field(name, label, value)

    /** Adds body text: paragraphs and bullet lists. */
    fun description(block: DescriptionBuilder.() -> Unit) {
        description.apply(block)
    }

    /** Adds keywords, shown like the technologies of a position. */
    fun tags(vararg tags: String) {
        this.tags += tags
    }

    internal fun build(scope: RenderScope, pageFit: PageFit) =
        CustomItem(fields.fields.toList(), description.build(), tags.toList(), scope, pageFit)
}

/** Builder for the entries of a section that a CV defines itself. */
@CvDsl
class ObjectsBuilder {
    internal val items = mutableListOf<CustomItem>()

    /**
     * Adds one entry.
     *
     * @param scope Render targets the element appears in.
     * @param pageFit Where the entry must land in the PDF.
     */
    fun item(
        scope: RenderScope = RenderScope.all,
        pageFit: PageFit = PageFit.Anywhere,
        block: ItemBuilder.() -> Unit,
    ) {
        items += ItemBuilder().apply(block).build(scope, pageFit)
    }
}
