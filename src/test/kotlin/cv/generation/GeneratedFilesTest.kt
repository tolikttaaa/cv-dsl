package cv.generation

import cv.dsl.cv
import cv.model.Cv
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createParentDirectories
import kotlin.io.path.exists
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GeneratedFilesTest {
    @TempDir
    lateinit var root: Path

    private val build by lazy { root.resolve("build") }
    private val files by lazy { GeneratedFiles(build.resolve("web"), build.resolve("cv-dsl/web.files")) }

    @Test
    fun `renamed sections and photos disappear with the next run`() {
        generate(document(section = "certs", photo = "images/old.png"))
        generate(document(section = "certs2", photo = "new.png"))

        assertEquals(listOf("certs2.tex"), build.resolve("latex/sections").names())
        for (format in listOf("latex", "web", "markdown")) {
            assertTrue(build.resolve("$format/new.png").exists())
            assertFalse(build.resolve("$format/images").exists(), "Empty directory left in $format")
        }
        generate(document(section = "certs2", photo = null))
        assertFalse(build.resolve("web/new.png").exists())
    }

    @Test
    fun `files of the user are kept`() {
        generate(document(section = "certs", photo = "images/old.png"))
        val own = listOf("web/CNAME", "web/images/own.png", "latex/sections/notes.tex")
        own.forEach { build.resolve(it).createParentDirectories().writeText("mine") }

        generate(document(section = "certs2", photo = null))

        own.forEach { assertEquals("mine", build.resolve(it).readText()) }
        assertEquals(listOf("own.png"), build.resolve("web/images").names())
    }

    @Test
    fun `the published directory contains no internal files`() {
        generate(document(section = "certs", photo = null))

        assertEquals(
            listOf("app.js", "favicon.png", "index.html", "pdf-viewer.js", "styles.css"),
            build.resolve("web").names(),
        )
        assertEquals(listOf("latex.files", "markdown.files", "web.files"), build.resolve("cv-dsl").names())
    }

    @Test
    fun `a failed run leaves the earlier files as they are`() {
        files.replace { it.resolve("index.html").writeText("first") }

        assertFailsWith<IllegalStateException> {
            files.replace {
                it.resolve("index.html").writeText("second")
                error("broken")
            }
        }

        assertEquals("first", build.resolve("web/index.html").readText())
        assertEquals(listOf("web.files"), build.resolve("cv-dsl").names())
    }

    @Test
    fun `a file renamed only in case survives`() {
        files.replace { it.resolve("Talks.html").writeText("first") }
        files.replace { it.resolve("talks.html").writeText("second") }

        assertEquals(listOf("talks.html"), build.resolve("web").names())
        assertEquals("second", build.resolve("web/talks.html").readText())
    }

    @Test
    fun `a file can become a directory`() {
        files.replace { it.resolve("photo").writeText("file") }
        files.replace { it.resolve("photo/ada.png").createParentDirectories().writeText("image") }

        assertEquals("image", build.resolve("web/photo/ada.png").readText())
    }

    @Test
    fun `a damaged list never removes files outside the output directory`() {
        val outside = root.resolve("outside.txt").apply { writeText("keep") }
        files.replace { it.resolve("index.html").writeText("page") }
        build.resolve("cv-dsl/web.files").writeText("../../outside.txt\n\n.\n$outside\n")

        files.replace { it.resolve("index.html").writeText("page") }

        assertEquals("keep", outside.readText())
        assertEquals("page", build.resolve("web/index.html").readText())
    }

    private fun generate(cv: Cv) = CvApplication(
        cv,
        assetSource = { _, target -> target.createParentDirectories().writeText("image") },
        report = {},
    ).generate(root)

    private fun document(section: String, photo: String?): Cv = cv {
        firstName = "Ada"
        photo?.let { photo(it) }
        experience("Certificates", "faAward", id = section) {}
    }

    private fun Path.names(): List<String> = listDirectoryEntries().filterNot(Files::isHidden).map { it.name }.sorted()
}
