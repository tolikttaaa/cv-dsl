package cv.testing

import cv.model.Cv
import cv.render.latex.LatexRenderer
import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.interactive.action.PDActionURI
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink
import org.apache.pdfbox.text.PDFTextStripper
import org.apache.pdfbox.text.TextPosition
import java.awt.image.BufferedImage
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.test.assertTrue

/** A CV compiled with the real LuaLaTeX. */
internal class CompiledPdf(path: Path) {
    /** A line of text and the distance of its baseline from the top of its page, in points. */
    private data class Line(val text: String, val baseline: Float)

    private val lines = mutableListOf<Line>()

    /** Text of the document, in reading order. */
    val text: String = Loader.loadPDF(path.toFile()).use { document ->
        object : PDFTextStripper() {
            // Called once per word.
            override fun writeString(text: String, positions: List<TextPosition>) {
                val baseline = positions.first().yDirAdj
                val line = lines.lastOrNull()?.takeIf { it.baseline == baseline }
                if (line != null) lines.removeLast()
                lines += Line(line?.text.orEmpty() + text, baseline)
                super.writeString(text, positions)
            }
        }.apply { sortByPosition = true }.getText(document)
    }

    /** Targets of all links, without duplicates. */
    val links: Set<String> = Loader.loadPDF(path.toFile()).use { document ->
        document.pages.flatMap { it.annotations }.filterIsInstance<PDAnnotationLink>()
            .mapNotNull { (it.action as? PDActionURI)?.uri }.toSet()
    }

    /** Vertical distance in points between the lines that contain [upper] and [lower]. */
    fun distance(upper: String, lower: String): Float = baseline(lower) - baseline(upper)

    private fun baseline(expected: String): Float =
        lines.single { expected.squeeze() in it.text.squeeze() }.baseline

    /**
     * Asserts that the PDF shows every one of [expected]. White space and case
     * are ignored: gaps between words are guessed from glyph positions, and
     * small capitals are read as capitals.
     */
    fun assertContains(vararg expected: String) {
        val actual = text.squeeze()
        expected.forEach { assertTrue(it.squeeze() in actual, "No '$it' in the PDF:\n$text") }
    }

    private fun String.squeeze(): String = filterNot(Char::isWhitespace).lowercase()
}

/**
 * Renders this CV into [directory] and compiles it once with [template], or with
 * the built-in template. A photo is replaced by a blank image.
 */
internal fun Cv.compilePdf(directory: Path, template: TestTemplate? = null): CompiledPdf {
    LatexRenderer.render(this, directory)
    template?.applyTo(directory)
    photo?.let {
        val image = BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB)
        ImageIO.write(image, "png", directory.resolve(it.file).toFile())
    }
    Lualatex.compile(directory, "cv.tex")
    return CompiledPdf(directory.resolve("cv.pdf"))
}
