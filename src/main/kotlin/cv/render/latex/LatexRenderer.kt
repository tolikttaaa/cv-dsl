package cv.render.latex

import cv.contract.SectionType
import cv.contract.toDocument
import cv.layout.LayoutManifest
import cv.model.Cv
import cv.model.RenderTarget
import cv.model.visibleTo
import cv.render.CvRenderer
import cv.render.validateForRendering
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.writeText

/**
 * Generates a compilable LaTeX source tree.
 *
 * `cv.tex` and one file per section contain the data of the CV as objects of
 * the [cv.contract.CvContract]. `cvdsl-base.sty` defines the commands for them,
 * and the template `cvdsl.cls` decides how they look. The tree also contains
 * the fonts and the PDF layout manifest ([LayoutManifest.FILE_NAME]) the PDF
 * build verifies the compiled page layout against.
 * [cv.generation.CvApplication] copies content-owned assets such as the
 * profile photo into the tree.
 */
object LatexRenderer : CvRenderer {

    /** Writes `cv.tex`, all section files, the layout manifest, and the bundled template into [outDir]. */
    override fun render(cv: Cv, outDir: Path) {
        val visible = cv.visibleTo(RenderTarget.PDF)
        visible.validateForRendering()
        val layout = LayoutManifest.of(visible).apply { validate() }
        val document = cv.toDocument(RenderTarget.PDF)
        val sections = Files.createDirectories(outDir.resolve("sections"))
        LatexTemplate.extractTo(outDir)
        outDir.resolve("cv.tex").writeText(document.renderLatexDocument(cv.latexSettings()))
        outDir.resolve(LayoutManifest.FILE_NAME).writeText(layout.render())
        for (section in document.sections) {
            sections.resolve("${section.fields[SectionType.id]}.tex").writeText(section.renderLatexSection())
        }
    }
}
