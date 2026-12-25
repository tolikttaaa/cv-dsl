package cv.render.markdown

import cv.contract.ContractObject
import cv.contract.ContractSection
import cv.contract.CvDocument
import cv.contract.DocumentType
import cv.contract.SectionKind
import cv.contract.SectionType

/** The Markdown document around the [MarkdownLayouts] of the single objects. */
internal object MarkdownTemplate {
    /** Renders the whole document. */
    fun render(document: CvDocument): String {
        val contacts = document.contacts.map { row -> row.joinToString(" · ", transform = MarkdownLayouts::contact) }
        val parts = listOf(header(document.fields), contacts.joinLines()) + document.sections.map(::section)
        return parts.joinBlocks() + "\n"
    }

    private fun header(document: ContractObject): String {
        val name = "${document[DocumentType.firstName]} ${document[DocumentType.lastName]}"
        return listOf(
            "# ${MarkdownText.escape(name)}",
            document[DocumentType.tagline]?.let { "*${MarkdownText.escape(it)}*" },
        ).joinLines()
    }

    private fun section(section: ContractSection): String {
        val objects = section.objects.map(MarkdownLayouts.objects::render)
        val content = when (section.type) {
            SectionKind.SKILLS.typeName -> (listOf("| Category | Skills |", "| --- | --- |") + objects).joinLines()
            SectionKind.EDUCATION.typeName -> objects.joinLines()
            else -> objects.joinBlocks()
        }
        return listOf("## ${MarkdownText.escape(section.fields[SectionType.title])}", content).joinBlocks()
    }
}

internal fun List<String?>.joinLines() = joinPresent("\n")

internal fun List<String?>.joinBlocks() = joinPresent("\n\n")

/** Joins the parts that have a content, so a missing field leaves no separator behind. */
internal fun List<String?>.joinPresent(separator: String) = filterNot { it.isNullOrEmpty() }.joinToString(separator)
