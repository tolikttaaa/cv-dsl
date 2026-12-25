package cv.render.markdown

import cv.model.Cv
import cv.model.RenderTarget
import cv.render.CvRenderer
import cv.render.toValidDocument
import java.nio.file.Files
import java.nio.file.Path

/** Generates a standalone Markdown representation of a CV. */
object MarkdownRenderer : CvRenderer {

    /** Generates `cv.md` in [outDir]. */
    override fun render(cv: Cv, outDir: Path) {
        val document = cv.toValidDocument(RenderTarget.MARKDOWN)
        require(document.sections.isNotEmpty()) { "A Markdown CV requires at least one section with an entry" }
        Files.createDirectories(outDir)
        outDir.resolve("cv.md").toFile().writeText(MarkdownTemplate.render(document))
    }
}
