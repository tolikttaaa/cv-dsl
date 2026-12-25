package cv.render.latex

import cv.dsl.DescriptionBuilder
import cv.dsl.richText
import cv.model.CvColor
import cv.model.Organization
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LatexTextTest {
    @Test
    fun `escapes every LaTeX special character`() {
        assertEquals(
            "\\textbackslash{}\\{\\}\\&\\%\\#\\_\\\$\\textasciitilde{}\\textasciicircum{}",
            LatexText.escape("\\{}&%#_\$~^"),
        )
        assertEquals("https://example.com/a\\%20b\\#part", LatexText.escapeUrl("https://example.com/a%20b#part"))
    }

    @Test
    fun `renders every inline style`() {
        val text = richText {
            +"plain "
            bold("bold")
            italic(" italic")
            colored(CvColor.BASE, " color")
            link("https://example.com/#part", " link")
            nowrap(" fixed")
        }

        val latex = LatexText.render(text)
        assertTrue(latex.contains("\\textbf{bold}"))
        assertTrue(latex.contains("\\emph{ italic}"))
        assertTrue(latex.contains("\\cvdslColored{basecolor}{ color}"))
        assertTrue(latex.contains("\\cvdslLink{https://example.com/\\#part}{ link}"))
        assertTrue(latex.contains("\\mbox{ fixed}"))
    }

    @Test
    fun `writes the places where a page can break`() {
        val description = DescriptionBuilder().apply {
            paragraph("Intro")
            allowPageBreak()
            bullets {
                item("first")
                allowPageBreak()
                item("second")
            }
        }.build()

        assertEquals(
            """
            Intro

            \cvdslAllowPageBreak

            \begin{itemize}
              \item {first}

              \cvdslAllowPageBreak
              \item {second}
            \end{itemize}
            """.trimIndent(),
            LatexValues.blocks(description),
        )
    }

    @Test
    fun `renders paragraphs and bullet lists`() {
        val description = DescriptionBuilder().apply {
            paragraph("Intro & context")
            bullets {
                item("first")
                item("second") { bold("second") }
            }
        }.build()

        assertEquals(
            """
            Intro \& context

            \begin{itemize}
              \item {first}
              \item {\textbf{second}}
            \end{itemize}
            """.trimIndent(),
            LatexValues.blocks(description),
        )
    }

    @Test
    fun `renders linked and unlinked organizations`() {
        assertEquals("Independent", LatexValues.organization(Organization("Independent")))
        assertEquals(
            "\\cvdslLink{https://example.com/a\\#b}{Example}",
            LatexValues.organization(Organization("Example", "https://example.com/a#b")),
        )
    }

    @Test
    fun `percent-encodes characters that a URL must not contain`() {
        val url = LatexText.escapeUrl("""mailto:a{b}\ c@example.com""")
        assertEquals("""mailto:a\%7Bb\%7D\%5C\%20c@example.com""", url)
    }

    @Test
    fun `lists keep their items apart`() {
        assertEquals("""\cvdslItems{{C\#}{Go, really}{}}""", LatexValues.textList(listOf("C#", "Go, really", "")))
    }
}
