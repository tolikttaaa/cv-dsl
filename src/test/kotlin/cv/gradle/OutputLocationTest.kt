package cv.gradle

import cv.testing.ConsumerBuild
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Every project writes to its own build directory, wherever that is. */
class OutputLocationTest {
    @TempDir
    lateinit var directory: Path

    private val outputs =
        listOf("latex/cv.tex", "web/index.html", "markdown/cv.md", "cv.pdf", "site/index.html", "site/cv.pdf")

    @Test
    fun `a custom build directory is used by every task`() {
        val build = ConsumerBuild(directory)
        build.project(configuration = "layout.buildDirectory.set(layout.projectDirectory.dir(\"out\"))")

        val result = build.run("generateCv")

        assertOutputs(directory.resolve("out"))
        assertFalse(directory.resolve("build/latex").exists())
        assertEquals(TaskOutcome.SUCCESS, result.task(":assembleSite")?.outcome)
        assertEquals(TaskOutcome.UP_TO_DATE, build.run("generateCv").task(":assembleSite")?.outcome)
    }

    @Test
    fun `subprojects generate their own CV in one build`() {
        val build = ConsumerBuild(directory)
        build.include("first", "second")
        build.project("first")
        build.project("second")

        build.run("generateCv")

        assertOutputs(directory.resolve("first/build"))
        assertOutputs(directory.resolve("second/build"))
        assertFalse(directory.resolve("build/latex").exists())
    }

    private fun assertOutputs(buildDirectory: Path) = outputs.forEach {
        assertTrue(buildDirectory.resolve(it).exists(), "$it is missing in $buildDirectory")
    }
}
