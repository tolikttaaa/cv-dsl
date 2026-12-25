package cv.render.web

import cv.contract.ContactType
import cv.contract.CvDocument
import cv.contract.CvTypes
import cv.contract.DetailType
import cv.contract.ObjectType
import cv.contract.SectionKind

/**
 * A page layout in HTML files. `docs/architecture.md` describes the syntax.
 *
 * | File | Layout of |
 * |---|---|
 * | `index.html` | the page |
 * | `sections/<type>.html` | a type of section, or `sections/default.html` for all others; both are optional |
 * | `objects/<type>.html` | a type of object; `objects/contact.html` and `objects/detail.html` are optional |
 *
 * All files are checked at once, also for types that the CV does not use.
 *
 * @property name Name for error messages.
 * @param types Types of the CV. The files can use the fields that it adds.
 * @param read Returns the content of a file, or `null` if it does not exist.
 */
internal class HtmlTemplate(
    val name: String,
    types: CvTypes = CvTypes.contract,
    private val read: (String) -> String?,
) {
    /** Layout of the page. */
    val page: List<HtmlNode> =
        requireNotNull(layout("index.html", HtmlScope.page)) { "Template \"$name\" has no index.html" }

    /** Ids of the sections that the page names, to place them or to check for them. */
    val namedSections: Set<String> = page.values().filterIsInstance<HtmlValue.Section>().map { it.id }.toSet()

    /** Ids of the sections that the page leaves out on purpose. */
    val omittedSections: Set<String> = page.values().filterIsInstance<HtmlValue.Omission>().map { it.id }.toSet()

    /** Layout of every type of section by its name. */
    val sections: Map<String, List<HtmlNode>>

    init {
        val contradiction = namedSections.intersect(omittedSections).firstOrNull()
        require(contradiction == null) {
            "$name/index.html contains both {{section:$contradiction}} and {{omit:$contradiction}}"
        }

        val default = layout("sections/default.html", HtmlScope.section) ?: plainSection
        sections = (SectionKind.entries.map { it.typeName } + types.own.map { it.typeName }).associateWith { type ->
            layout("sections/$type.html", HtmlScope.section) ?: default
        }
    }

    /** Layouts of the types of objects that the template supports. */
    val objects: Map<ObjectType, List<HtmlNode>> = buildMap {
        for (type in types.all + ContactType + DetailType) {
            layout("objects/$type.html", HtmlScope.of(type))?.let { put(type, it) }
        }
    }

    /** The type whose layout shows an object of [type]. A type that a CV defines itself can use the one of its base. */
    fun layoutType(type: ObjectType): ObjectType = if (type in objects) type else type.base

    /** Fills the layouts with [document]. */
    fun render(document: CvDocument): String = HtmlPage(this, document).render()

    /** Reads a layout without the line break at the end of its file, which would be a space between two objects. */
    private fun layout(file: String, scope: HtmlScope): List<HtmlNode>? =
        read(file)?.let { HtmlLayoutParser("$name/$file", it.trimEnd()).parse(scope) }

    private companion object {
        val plainSection = HtmlLayoutParser(
            file = "sections/default.html",
            source = "<section id=\"{{id}}\">\n<h2>{{title}}</h2>\n{{objects}}\n</section>",
        ).parse(HtmlScope.section)
    }
}
