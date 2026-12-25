package cv.generation

import cv.model.Cv
import cv.testing.namedCv
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.util.HexFormat
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createDirectories
import kotlin.io.path.createParentDirectories
import kotlin.io.path.createSymbolicLinkPointingTo
import kotlin.io.path.deleteIfExists
import kotlin.io.path.deleteRecursively
import kotlin.io.path.exists
import kotlin.io.path.isSymbolicLink
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

@OptIn(ExperimentalPathApi::class)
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
    fun `a damaged list never removes files`() {
        val outside = root.resolve("outside.txt").apply { writeText("keep") }
        files.replace { it.resolve("index.html").writeText("page") }
        build.resolve("web/CNAME").writeText("mine")
        val checksums = listOf("keep", "mine").associateWith { it.sha256() }
        build.resolve("cv-dsl/web.files").writeText(
            """
            ${checksums["keep"]}  ../../outside.txt
            ${checksums["keep"]}  $outside
            ${checksums["mine"]}  .
            CNAME

            """.trimIndent(),
        )

        files.replace { it.resolve("index.html").writeText("page") }

        assertEquals("keep", outside.readText())
        assertEquals("mine", build.resolve("web/CNAME").readText())
        assertEquals("page", build.resolve("web/index.html").readText())
    }

    @Test
    fun `a generated file that the user replaced is kept`() {
        files.replace { it.resolve("photo.png").writeText("generated") }
        build.resolve("web/photo.png").writeText("mine")

        repeat(2) { files.replace { it.resolve("index.html").writeText("page") } }

        assertEquals("mine", build.resolve("web/photo.png").readText())
    }

    @Test
    fun `cleaning does not follow symbolic links`() {
        files.replace { it.resolve("images/old.png").createParentDirectories().writeText("image") }
        val outside = root.resolve("outside").createDirectories()
        outside.resolve("old.png").writeText("image")
        build.resolve("web/images").deleteRecursively()
        build.resolve("web/images").createSymbolicLinkPointingTo(outside)

        files.replace { it.resolve("index.html").writeText("page") }

        assertEquals("image", outside.resolve("old.png").readText())
        assertTrue(build.resolve("web/images").isSymbolicLink())
    }

    @Test
    fun `writing does not follow symbolic links`() {
        val outside = root.resolve("outside").createDirectories()
        outside.resolve("new.png").writeText("mine")
        build.resolve("web").createDirectories().resolve("images").createSymbolicLinkPointingTo(outside)

        val error = assertFailsWith<IllegalStateException> {
            files.replace { it.resolve("images/new.png").createParentDirectories().writeText("image") }
        }

        assertContains(error.message.orEmpty(), "images is a symbolic link")
        assertEquals("mine", outside.resolve("new.png").readText())
    }

    @Test
    fun `the output directory itself can be a symbolic link`() {
        val outside = root.resolve("outside").createDirectories()
        build.createDirectories().resolve("web").createSymbolicLinkPointingTo(outside)

        files.replace { it.resolve("old.html").writeText("page") }
        files.replace { it.resolve("index.html").writeText("page") }

        assertEquals(listOf("index.html"), outside.names())
    }

    @Test
    fun `a conflict is found before anything changes`() {
        files.replace {
            it.resolve("a.html").writeText("first")
            it.resolve("old.png").writeText("image")
        }
        val own = build.resolve("web/app.js/own.txt").createParentDirectories().apply { writeText("mine") }
        build.resolve("web/z.png").writeText("mine")

        val error = assertFailsWith<IllegalStateException> {
            files.replace { directory ->
                listOf("a.html", "app.js", "z.png").forEach { directory.resolve(it).writeText("second") }
            }
        }

        assertContains(error.message.orEmpty(), "app.js is a directory")
        assertEquals("first", build.resolve("web/a.html").readText())
        assertEquals("image", build.resolve("web/old.png").readText())
        // The failed run must not claim files that it never wrote.
        own.parent.deleteRecursively()
        files.replace { it.resolve("a.html").writeText("third") }
        assertEquals("mine", build.resolve("web/z.png").readText())
        assertFalse(build.resolve("web/old.png").exists())
    }

    @Test
    fun `a user directory in place of an old generated file does not break the build`() {
        files.replace { it.resolve("photo").writeText("image") }
        build.resolve("web/photo").deleteIfExists()
        build.resolve("web/photo/own.png").createParentDirectories().writeText("mine")

        files.replace { it.resolve("index.html").writeText("page") }

        assertEquals("mine", build.resolve("web/photo/own.png").readText())
    }

    @Test
    fun `a file name with a line break is rejected`() {
        build.resolve("web").createDirectories().resolve("CNAME").writeText("mine")

        repeat(2) {
            assertFailsWith<IllegalArgumentException> {
                files.replace { it.resolve("old.png\nCNAME").writeText("image") }
            }
        }

        assertEquals(listOf("CNAME"), build.resolve("web").names())
    }

    @Test
    fun `runs at the same time do not disturb each other`() {
        val firstStarted = CountDownLatch(1)
        val secondFinished = CountDownLatch(1)
        val first = CompletableFuture.runAsync {
            files.replace {
                firstStarted.countDown()
                secondFinished.await(1, TimeUnit.MINUTES)
                it.resolve("index.html").writeText("first")
            }
        }
        firstStarted.await(1, TimeUnit.MINUTES)
        files.replace { it.resolve("index.html").writeText("second") }
        secondFinished.countDown()
        first.get(1, TimeUnit.MINUTES)

        assertEquals("first", build.resolve("web/index.html").readText())
        assertEquals(listOf("web.files"), build.resolve("cv-dsl").names())
    }

    private fun String.sha256(): String =
        HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(toByteArray()))

    private fun generate(cv: Cv) = CvApplication(
        cv,
        assetSource = { _, target -> target.createParentDirectories().writeText("image") },
        report = {},
    ).generate(root)

    private fun document(section: String, photo: String?): Cv = namedCv {
        firstName = "Ada"
        photo?.let { photo(it) }
        skills("Certificates", "faAward", id = section) { entry("Technical", listOf("Kotlin")) }
    }

    private fun Path.names(): List<String> = listDirectoryEntries().filterNot(Files::isHidden).map { it.name }.sorted()
}
