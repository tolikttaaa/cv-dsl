package cv.render.web

import cv.contract.ContactType
import cv.contract.ContractObject
import cv.contract.ContractSection
import cv.contract.CvDocument
import cv.contract.ObjectLayouts

/** One page: [document] in the layouts of [template]. */
internal class HtmlPage(private val template: HtmlTemplate, private val document: CvDocument) {
    private val values = HtmlValues(::part)
    private val sections = document.sections.filter { it.id !in template.omittedSections }
    private val shownSections = mutableSetOf<String>()

    /** The objects with a value on the page. An object can be without one although its layout was used. */
    private val shownObjects = mutableSetOf<ContractObject>()

    /** Writes the page. Fails if it does not show each section exactly once, so that no part of a CV gets lost. */
    fun render(): String {
        val html = template.page.write(Context(listOf(document.fields)))
        for (id in sections.map { it.id }) {
            require(id in shownSections) {
                val remaining = if (id in template.namedSections) "" else " or {{sections:remaining}}"
                "${template.name}/index.html does not show the section \"$id\". Place it with {{section:$id}}" +
                    "$remaining, or leave it out on purpose with {{omit:$id}}"
            }
        }
        return html + "\n"
    }

    private fun List<HtmlNode>.write(context: Context): String = joinToString("") { node ->
        when (node) {
            is HtmlNode.Text -> node.html
            is HtmlNode.Insert -> node.write(context)
            is HtmlNode.Block -> {
                val items = items(node.value, context)
                when (node.kind) {
                    HtmlBlock.REPEAT -> items.joinToString("") { node.content.write(context.inside(it)) }
                    HtmlBlock.PRESENT -> if (items.isEmpty()) "" else node.content.write(context)
                    HtmlBlock.MISSING -> if (items.isEmpty()) node.content.write(context) else ""
                }
            }
        }
    }

    private fun HtmlNode.Insert.write(context: Context): String {
        val field = if (value is HtmlValue.Item) value.list else value
        if (field is HtmlValue.OfField) context.markShown(field)
        // Unlike its single items, a whole list has separators.
        if (value is HtmlValue.OfField) return context.current(value).write(value.field, values).orEmpty()
        val items = items(value, context)
        require(value !is HtmlValue.Section || items.isNotEmpty()) {
            val name = "section:${(value as HtmlValue.Section).id}"
            "$place: The CV has no such section as {{$name}}. " +
                "Use {{#$name}}{{.}}{{/$name}} if the template also supports CVs without it"
        }
        return items.joinToString("\n") { it.write() }
    }

    private fun items(value: HtmlValue, context: Context): List<Item> = when (value) {
        is HtmlValue.OfField ->
            context.current(value).writeItems(value.field, values).map { Item(it.element) { it.text } }
        is HtmlValue.Item -> listOfNotNull(context.item)
        HtmlValue.Contacts -> document.contacts.flatten().map { Item(it) { part(it) } }
        HtmlValue.ContactIcon -> {
            val contact = context.objects.first { it.type == ContactType }
            listOf(Item { values.contactIcon(contact[ContactType.kind]) })
        }
        HtmlValue.Objects -> {
            val section = checkNotNull(context.section)
            section.objects.map { Item { write(it, section) } }
        }
        HtmlValue.Sections -> sections.map(::item)
        HtmlValue.RemainingSections -> sections.filter { it.id !in template.namedSections }.map(::item)
        is HtmlValue.Section -> document.sections.filter { it.id == value.id }.map(::item)
        is HtmlValue.Omission -> emptyList()
    }

    private fun item(section: ContractSection) = Item(section.fields) {
        require(shownSections.add(section.id)) {
            "${template.name}/index.html shows the section \"${section.id}\" twice"
        }
        val context = Context(listOf(section.fields, document.fields), section = section)
        val html = template.sections.getValue(section.type).write(context)
        section.objects.find { it !in shownObjects }?.let { lost ->
            throw IllegalArgumentException(
                "Template \"${template.name}\" shows nothing of an object in the section \"${section.id}\", which " +
                    "has the fields ${lost.presentFields.joinToString()}. The layout of \"${section.type}\" " +
                    "sections needs {{objects}}, and objects/${template.layoutType(lost.type)}.html needs a value " +
                    "that every object has",
            )
        }
        html
    }

    /** Marks the object with this [field] as shown, and the objects around it, if the field has a value. */
    private fun Context.markShown(field: HtmlValue.OfField) {
        val owner = current(field)
        if (field.field in owner.presentFields) shownObjects += objects.dropWhile { it !== owner }
    }

    private fun write(element: ContractObject, section: ContractSection): String {
        val layout = template.objects[template.layoutType(element.type)]
            ?: error(ObjectLayouts.missingLayout(template.name, element.type))
        return layout.write(Context(listOf(element, section.fields, document.fields)))
    }

    /** Writes a contact or a detail. The template does not need a layout for them. */
    private fun part(part: ContractObject): String =
        template.objects[part.type]?.write(Context(listOf(part, document.fields))) ?: plainPart(part)

    /**
     * What the names of a layout stand for.
     *
     * @property objects The current objects, starting with the innermost one.
     */
    private class Context(
        val objects: List<ContractObject>,
        val item: Item? = null,
        val section: ContractSection? = null,
    ) {
        fun current(value: HtmlValue.OfField): ContractObject = objects.first { it.type.base == value.type.base }

        fun inside(item: Item) = Context(listOfNotNull(item.element) + objects, item, section)
    }

    /**
     * One item of a value.
     *
     * @property element The item itself if a layout can use its fields.
     * @property write Writes the item. A section counts as shown only then, not when a page uses just its title.
     */
    private class Item(val element: ContractObject? = null, val write: () -> String)
}
