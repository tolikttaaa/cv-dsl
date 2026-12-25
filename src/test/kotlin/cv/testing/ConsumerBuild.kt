package cv.testing

import cv.generation.CvApplication
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import java.io.File
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText

/**
 * A real Gradle build of a consumer in [directory]. Its projects take the CV,
 * the library and all plugins from the classpath of these tests, so nothing is
 * downloaded, and compile the PDF with a fake LuaLaTeX.
 */
internal class ConsumerBuild(private val directory: Path) {
    private val lualatex = fakeLualatex(directory.resolve("lualatex"))

    init {
        directory.resolve("settings.gradle.kts").writeText("")
        // The consumers contain no Kotlin code, so they need no standard library.
        directory.resolve("gradle.properties").writeText("kotlin.stdlib.default.dependency=false\n")
    }

    /** Adds [names] as subprojects. */
    fun include(vararg names: String) {
        directory.resolve("settings.gradle.kts").writeText(names.joinToString("\n") { "include(\"$it\")" })
    }

    /** Writes the build script of the project at [path], which generates [sampleCv]. */
    fun project(path: String = ".", configuration: String = "") {
        directory.resolve(path).createDirectories().resolve("build.gradle.kts").writeText(
            """
            plugins {
                id("org.jetbrains.kotlin.jvm")
                id("cv.dsl.generation")
            }
            dependencies { runtimeOnly(files(${testClasspath.joinToString { "\"${it.invariantSeparatorsPath}\"" }})) }
            cvGeneration {
                mainClass.set("cv.testing.ConsumerBuildKt")
                lualatexExecutable.set("$lualatex")
            }
            $configuration
            """.trimIndent(),
        )
    }

    fun run(vararg arguments: String): BuildResult = GradleRunner.create()
        .withProjectDir(directory.toFile())
        .withPluginClasspath(testClasspath)
        // There is nothing to compile, and the task would download a compiler.
        .withArguments(*arguments, "-x", "compileKotlin", "--configuration-cache", "--stacktrace")
        .build()

    private companion object {
        /** Everything except Gradle itself, which the build provides. */
        val testClasspath: List<File> = System.getProperty("java.class.path").split(File.pathSeparator)
            .map(::File)
            .filterNot { it.name.startsWith("gradle-") || "generated-gradle-jars" in it.path }
    }
}

/** Entry point of the consumers in [ConsumerBuild]. */
fun main(args: Array<String>) = CvApplication(sampleCv.copy(photo = null)).run(args)
