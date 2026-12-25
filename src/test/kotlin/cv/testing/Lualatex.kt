package cv.testing

import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Assumptions.abort
import java.io.File
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The real LuaLaTeX for tests that compile documents.
 *
 * Without it these tests are skipped, so contributors do not need a TeX
 * installation. The LaTeX job in CI sets [REQUIRED_VARIABLE], which turns the
 * skip into a failure: a broken installation must not look like a success.
 */
internal object Lualatex {
    const val REQUIRED_VARIABLE = "CV_DSL_REQUIRE_LATEX"

    private const val TIMEOUT_MINUTES = 2L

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

    /**
     * Compiles [file] inside [directory] and returns the output of LuaLaTeX.
     * A TeX error or an endless loop fails the test.
     */
    fun compile(directory: Path, file: String): String {
        val (exitCode, output) = run(directory, file)
        assertEquals(0, exitCode, output)
        return output
    }

    /** Compiles [file] inside [directory] and returns the messages of all TeX errors. */
    fun errors(directory: Path, file: String): List<String> =
        run(directory, file).second.lines().filter { it.startsWith("! ") }.map { it.removePrefix("! ") }

    private fun run(directory: Path, file: String): Pair<Int, String> {
        val log = directory.resolve("$file.output").toFile()
        val process = ProcessBuilder(executable(), "-interaction=nonstopmode", file)
            .directory(directory.toFile())
            .redirectErrorStream(true)
            .redirectOutput(log)
            // TeX breaks longer lines, also inside a message.
            .apply { environment()["max_print_line"] = "1000" }
            .start()
        val finished = process.waitFor(TIMEOUT_MINUTES, TimeUnit.MINUTES)
        if (!finished) process.destroyForcibly()
        assertTrue(finished, "LuaLaTeX did not finish within $TIMEOUT_MINUTES minutes")
        return process.exitValue() to log.readText()
    }

    private fun isRunnable(executable: String): Boolean = runCatching {
        ProcessBuilder(executable, "--version")
            .redirectErrorStream(true)
            .redirectOutput(File.createTempFile("lualatex", ".version").apply { deleteOnExit() })
            .start()
            .waitFor() == 0
    }.getOrDefault(false)
}
