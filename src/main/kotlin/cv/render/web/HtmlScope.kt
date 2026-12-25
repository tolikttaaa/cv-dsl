package cv.render.web

import cv.contract.ContactType
import cv.contract.DetailType
import cv.contract.DocumentType
import cv.contract.FieldKind
import cv.contract.ObjectType
import cv.contract.SectionType
import cv.render.safeSectionId

/**
 * Knows what the names in a part of a layout refer to. Names are resolved
 * without a CV, so a wrong one is found even if no CV uses the layout.
 *
 * A name such as `role` belongs to the current object. The objects around it
 * need their type, for example `section.title`. So a new field in the contract
 * never changes the meaning of a name in an existing template.
 *
 * @property objects The current objects, starting with the innermost one.
 * @property item What `{{.}}` stands for, or `null` outside of a repeated block.
 */
internal class HtmlScope private constructor(private val objects: List<Names>, private val item: HtmlValue.Item?) {
    private constructor(vararg objects: Names) : this(objects.toList(), item = null)

    /** The scope inside a block that repeats the items of [value]. */
    fun inside(value: HtmlValue): HtmlScope {
        val names = when (value) {
            is HtmlValue.OfField -> (value.field.kind as? FieldKind.ObjectList)?.let { names(it.type) }
            HtmlValue.Contacts -> contact
            HtmlValue.Sections, HtmlValue.RemainingSections, is HtmlValue.Section -> Names(SectionType)
            else -> null
        }
        return HtmlScope(listOfNotNull(names) + objects, HtmlValue.Item(value))
    }

    /** What [tag] refers to. Fails if there is no such thing here. */
    fun resolve(tag: HtmlToken.Tag): HtmlValue {
        val owner = objects.find { tag.name.startsWith(it.prefix) }
        val value = when {
            tag.name == ITEM -> item
            owner != null -> owner.find(tag.name.removePrefix(owner.prefix))
            else -> objects.first().find(tag.name)
        }
        return requireNotNull(value) {
            "${tag.place}: $tag is unknown here. Available are ${availableNames().joinToString()}"
        }
    }

    private fun availableNames(): List<String> =
        objects.first().all + objects.drop(1).flatMap { names -> names.all.map { names.prefix + it } } +
            listOfNotNull(item?.let { ITEM })

    /**
     * What belongs to an object of [type].
     *
     * @param others Everything besides the fields of the type.
     * @param sectionTags Starts of names that end with the id of a section.
     */
    private class Names(
        type: ObjectType,
        others: Map<String, HtmlValue> = emptyMap(),
        private val sectionTags: Map<String, (String) -> HtmlValue> = emptyMap(),
    ) {
        private val values = type.fields.associate { it.name to HtmlValue.OfField(type, it) } + others

        /** Start of these names when the object is not the current one. */
        val prefix = "$type."

        val all: List<String> = values.keys.toList() + sectionTags.keys.map { "$it<id>" }

        fun find(name: String): HtmlValue? = values[name] ?: sectionTags.firstNotNullOfOrNull { (start, value) ->
            val id = name.removePrefix(start)
            if (id != name && id.matches(safeSectionId)) value(id) else null
        }
    }

    companion object {
        private const val ITEM = "."

        private val contacts = mapOf("contacts" to HtmlValue.Contacts)
        private val document = Names(DocumentType, contacts)
        private val contact = Names(ContactType, mapOf("icon:kind" to HtmlValue.ContactIcon))

        /** Scope of the whole page. */
        val page = HtmlScope(
            Names(
                DocumentType,
                contacts + mapOf("sections" to HtmlValue.Sections, "sections:remaining" to HtmlValue.RemainingSections),
                mapOf("section:" to HtmlValue::Section, "omit:" to HtmlValue::Omission),
            ),
        )

        /** Scope of the layout of a section. */
        val section = HtmlScope(Names(SectionType, mapOf("objects" to HtmlValue.Objects)), document)

        /** Scope of the layout of an object. */
        fun of(type: ObjectType): HtmlScope = when (type) {
            // It does not always belong to a section. It is one of the contacts, so it cannot contain them.
            ContactType -> HtmlScope(contact, Names(DocumentType))
            // It belongs to objects of different types.
            DetailType -> HtmlScope(names(type), document)
            else -> HtmlScope(names(type), Names(SectionType), document)
        }

        private fun names(type: ObjectType) = if (type == ContactType) contact else Names(type)
    }
}
