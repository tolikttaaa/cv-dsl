package cv.testing

import cv.model.Cv
import cv.render.latex.LatexRenderer
import org.apache.pdfbox.Loader
import org.apache.pdfbox.text.PDFTextStripper
import java.awt.image.BufferedImage
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.test.assertTrue

/** A CV compiled with the real LuaLaTeX. */
internal class CompiledPdf(path: Path) {
    /** Text of every page, in reading order. */
    val pages: List<String> = Loader.loadPDF(path.toFile()).use { document ->
        (1..document.numberOfPages).map { page ->
            PDFTextStripper().apply {
                sortByPosition = true
                startPage = page
                endPage = page
            }.getText(document)
        }
    }

    val text: String = pages.joinToString("\n")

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

/** Renders this CV into [directory] and compiles it once. A photo is replaced by a blank image. */
internal fun Cv.compilePdf(directory: Path): CompiledPdf {
    LatexRenderer.render(this, directory)
    photo?.let {
        val image = BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB)
        ImageIO.write(image, "png", directory.resolve(it.file).toFile())
    }
    Lualatex.compile(directory, "cv.tex")
    return CompiledPdf(directory.resolve("cv.pdf"))
}
