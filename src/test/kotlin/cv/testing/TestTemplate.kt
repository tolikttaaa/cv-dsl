package cv.testing

import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.assertNotEquals

/** A LaTeX template for tests: the document class [name] with the code [source]. */
internal class TestTemplate(private val name: String, private val source: String) {
    /** Makes the LaTeX sources in [directory] use this template instead of the built-in one. */
    fun applyTo(directory: Path) {
        directory.resolve("$name.cls").writeText(source)
        val document = directory.resolve("cv.tex")
        val original = document.readText()
        val changed = original.replace("""\documentclass[localFont,alternative]{cvdsl}""", """\documentclass{$name}""")
        assertNotEquals(original, changed, "The document class is not the built-in template")
        document.writeText(changed)
    }

    companion object {
        /** A complete template that shares nothing with the built-in one. */
        val sidebar: TestTemplate = TestTemplate("sidebar", resource("sidebar.cls"))

        /** The example in the documentation of `cvdsl-base.sty`. It has layouts only for works and contacts. */
        val documentedExample: String = resource("template/cvdsl-base.sty")
            .substringAfter("── Smallest template").substringBefore("── Commands for templates")
            .lines().filter { it.startsWith("%%   ") && "…" !in it }
            .joinToString("\n") { it.removePrefix("%%   ") }

        /** The source of the documented example, called "plain", with layouts for the types that it leaves out. */
        val plain: String = documentedExample + "\n" + """
            \cvdslObjectLayout{summary}{\cvdslField{description}\cvdslMark\par}
            \cvdslObjectLayout{skill}{\cvdslField{category}: \cvdslField{skills}\cvdslMark\par}
            \cvdslObjectLayout{project}{\cvdslField{name}\cvdslMark\par}
            \cvdslObjectLayout{education}{\cvdslField{degree}\cvdslMark\par}
            \cvdslObjectLayout{referee}{\cvdslField{name}, \cvdslField{contacts}\cvdslMark\par}
            \cvdslObjectLayout{item}{\cvdslField{title}\cvdslMark\par}
        """.trimIndent()

        private fun resource(path: String): String =
            checkNotNull(TestTemplate::class.java.getResource("/cv/render/latex/$path")).readText()
    }
}
