package cv.render.markdown

import cv.contract.toDocument
import cv.model.Cv
import cv.model.RenderTarget
import cv.model.visibleTo
import cv.render.CvRenderer
import cv.render.validateForRendering
import java.nio.file.Files
import java.nio.file.Path

/** Generates a standalone Markdown representation of a CV. */
object MarkdownRenderer : CvRenderer {

    /** Generates `cv.md` in [outDir]. */
    override fun render(cv: Cv, outDir: Path) {
        cv.visibleTo(RenderTarget.MARKDOWN).validateForRendering()
        val document = cv.toDocument(RenderTarget.MARKDOWN)
        require(document.sections.isNotEmpty()) { "A Markdown CV requires at least one section" }
        Files.createDirectories(outDir)
        outDir.resolve("cv.md").toFile().writeText(MarkdownTemplate.render(document))
    }
}
