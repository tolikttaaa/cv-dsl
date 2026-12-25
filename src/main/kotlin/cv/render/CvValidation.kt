package cv.render

import cv.contract.CvDocument
import cv.contract.SectionType
import cv.contract.toDocument
import cv.model.Cv
import cv.model.RenderTarget
import java.nio.file.Path

/** What an id of a section looks like. It becomes a file name and a part of web addresses. */
internal val safeSectionId = Regex("[A-Za-z0-9][A-Za-z0-9_-]*")
private val safeIcon = Regex("fa[A-Za-z0-9]+")
private val latexLength = Regex("[0-9]+(?:\\.[0-9]+)?(?:pt|mm|cm|in|em|ex)")

/**
 * The elements of this CV that [target] shows. Rejects values that would escape
 * output directories or inject generated markup.
 */
internal fun Cv.toValidDocument(target: RenderTarget): CvDocument = toDocument(target).also { document ->
    document.requireSafeSections()
    requireSafePhoto()
}

private fun CvDocument.requireSafeSections() {
    val duplicateIds = sections.groupingBy { it.id }.eachCount().filterValues { it > 1 }.keys
    require(duplicateIds.isEmpty()) { "Section ids must be unique; duplicates: ${duplicateIds.sorted()}" }
    sections.forEach { section ->
        require(section.id.matches(safeSectionId)) {
            "Section id must contain only letters, numbers, '-' and '_': ${section.id}"
        }
        val icon = section.fields[SectionType.icon]
        require(icon.matches(safeIcon)) { "Section icon must be a FontAwesome command such as faSuitcase: $icon" }
    }
}

private fun Cv.requireSafePhoto() {
    photo?.let {
        val path = Path.of(it.file)
        require(it.file.isNotBlank() && !path.isAbsolute && !path.normalize().startsWith("..")) {
            "CV asset path must be relative and remain inside the output directory: ${it.file}"
        }
        require(it.size.matches(latexLength)) {
            "Photo size must be a positive LaTeX length such as 2.2cm: ${it.size}"
        }
    }
}
