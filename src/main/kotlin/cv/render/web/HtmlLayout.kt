package cv.render.web

import cv.contract.Field
import cv.contract.FieldKind
import cv.contract.ObjectType

/** A part of a layout. */
internal sealed interface HtmlNode {
    /** HTML that is written as it is. */
    class Text(val html: String) : HtmlNode

    /** `{{role}}`: inserts [value]. [place] is the file and line. */
    class Insert(val value: HtmlValue, val place: String) : HtmlNode

    /** `{{#tags}}…{{/tags}}`: shows [content] depending on [value]. */
    class Block(val kind: HtmlBlock, val value: HtmlValue, val content: List<HtmlNode>) : HtmlNode
}

/** How often a block is shown. [sign] is the character at the start of its tag. */
internal enum class HtmlBlock(val sign: String) {
    /** Once for each item, so also once for a single value. */
    REPEAT("#"),

    /** Once if there is a value. */
    PRESENT("?"),

    /** Once if there is no value. */
    MISSING("^"),
}

/** What a tag refers to. Every value is a list of items: a single value has one item, and a missing one has none. */
internal sealed interface HtmlValue {
    /** A field of the current object of [type]. */
    class OfField(val type: ObjectType, val field: Field<*>) : HtmlValue

    /** `{{.}}`: the current item of the innermost repeated block, one of [list]. */
    class Item(val list: HtmlValue) : HtmlValue

    /** `{{contacts}}` of the document. */
    data object Contacts : HtmlValue

    /** `{{icon:kind}}`: the icon for the kind of the current contact. */
    data object ContactIcon : HtmlValue

    /** `{{objects}}`: the objects of the current section, each in the layout of its type. */
    data object Objects : HtmlValue

    /** `{{sections}}`: all sections that the page does not omit, each in the layout of its type. */
    data object Sections : HtmlValue

    /** `{{sections:remaining}}`: the sections that the page does not name. */
    data object RemainingSections : HtmlValue

    /** `{{section:skills}}`: the section with this [id]. */
    class Section(val id: String) : HtmlValue

    /** `{{omit:skills}}`: nothing. The page leaves out this section on purpose. */
    class Omission(val id: String) : HtmlValue
}

private val plainKinds = setOf(FieldKind.Text, FieldKind.TextList, FieldKind.Url, FieldKind.File)

/** Whether the value is escaped text without HTML. */
internal val HtmlValue.isPlain: Boolean
    get() = when (this) {
        is HtmlValue.OfField -> field.kind in plainKinds
        is HtmlValue.Item -> list.isPlain
        else -> false
    }

/** All values that this layout uses, including those of its blocks. */
internal fun List<HtmlNode>.values(): List<HtmlValue> = flatMap { node ->
    when (node) {
        is HtmlNode.Text -> emptyList()
        is HtmlNode.Insert -> listOf(node.value)
        is HtmlNode.Block -> node.content.values() + node.value
    }
}
