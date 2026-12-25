package cv.render.web

import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/** The template of the web page that is bundled with the library. */
internal object WebTemplate {
    /** The layouts of the page. */
    val layouts = HtmlTemplate("web") { file -> open(file)?.use { it.readBytes().decodeToString() } }

    private val assets = listOf("styles.css", "app.js", "pdf-viewer.js", "favicon.png")

    /** Copies the files that the page loads into [outDir], overwriting stale copies. */
    fun extractTo(outDir: Path) {
        for (asset in assets) {
            val stream = open(asset) ?: error("Bundled web template resource not found: $asset")
            stream.use { Files.copy(it, outDir.resolve(asset), StandardCopyOption.REPLACE_EXISTING) }
        }
    }

    private fun open(file: String): InputStream? = javaClass.getResourceAsStream("/cv/render/web/template/$file")
}
