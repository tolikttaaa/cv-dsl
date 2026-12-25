package cv.testing

import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Assumptions.abort
import java.io.File
import java.nio.file.Path
import kotlin.test.assertEquals

/**
 * The real LuaLaTeX for tests that compile documents.
 *
 * Without it these tests are skipped, so contributors do not need a TeX
 * installation. The LaTeX job in CI sets [REQUIRED_VARIABLE], which turns the
 * skip into a failure: a broken installation must not look like a success.
 */
internal object Lualatex {
    const val REQUIRED_VARIABLE = "CV_DSL_REQUIRE_LATEX"

    private val candidates = listOf("/Library/TeX/texbin/lualatex", "lualatex")

    /** Path of an installed LuaLaTeX; skips or fails the calling test when there is none. */
    fun executable(
        candidates: List<String> = this.candidates,
        required: Boolean = System.getenv(REQUIRED_VARIABLE).toBoolean(),
    ): String = candidates.firstOrNull(::isRunnable) ?: if (required) {
        fail("LuaLaTeX is not installed, but $REQUIRED_VARIABLE is set. Looked for: ${candidates.joinToString()}")
    } else {
        abort("LuaLaTeX is not installed")
    }

    /** Compiles [file] inside [directory] and returns the output of LuaLaTeX. Any TeX error fails the test. */
    fun compile(directory: Path, file: String): String {
        val process = ProcessBuilder(executable(), "-interaction=nonstopmode", file)
            .directory(directory.toFile())
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        assertEquals(0, process.waitFor(), output)
        return output
    }

    private fun isRunnable(executable: String): Boolean = runCatching {
        ProcessBuilder(executable, "--version")
            .redirectErrorStream(true)
            .redirectOutput(File.createTempFile("lualatex", ".version").apply { deleteOnExit() })
            .start()
            .waitFor() == 0
    }.getOrDefault(false)
}
