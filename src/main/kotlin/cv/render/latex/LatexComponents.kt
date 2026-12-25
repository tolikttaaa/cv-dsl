package cv.render.latex

import cv.model.Bullets
import cv.model.CodeHost
import cv.model.Description
import cv.model.Organization
import cv.model.Paragraph
import cv.model.Section
import cv.model.Social
import cv.render.ElementRenderer

internal fun Section.renderLatexTitle(context: LatexRenderContext): String =
    """\sectionTitle[${context.markKey}]{${latexEscape(title)}}{\$icon}""" + "\n"

internal object LatexSocialRenderer : ElementRenderer<Social, LatexRenderContext> {
    override fun render(element: Social, context: LatexRenderContext): String = when (element) {
        is Social.Phone -> """\smartphone{${latexEscape(element.number)}}"""
        is Social.Telegram -> """\telegram{${latexEscape(element.handle)}}"""
        is Social.Email -> """\email{${latexEscape(element.address)}}"""
        is Social.LinkedIn -> """\linkedin{${latexEscape(element.handle)}}"""
        is Social.LeetCode -> """\leetcode{${latexEscape(element.handle)}}"""
        is Social.GitHub -> """\github{${latexEscape(element.handle)}}"""
        is Social.Address -> """\address{${latexEscape(element.text)}}"""
    }
}

/** The name with its host and link, or nothing if there is no name. */
internal fun Organization.renderLatex(emphasized: Boolean): String {
    if (name.isBlank()) return ""
    val text = latexEscape(name) +
        host?.let { """ \textbar{} ${latexEscape(it.displayName)}\enspace\${it.latexSymbol}""" }.orEmpty()
    val label = if (emphasized) """\textbf{$text}""" else text
    return url?.let { """\link{${LatexText.escapeUrl(it)}}{$label}""" } ?: label
}

/** `cvdsl.cls` icon alias of a code host. */
private val CodeHost.latexSymbol: String
    get() = when (this) {
        CodeHost.GITHUB -> "githubSymbol"
        CodeHost.GITLAB -> "gitlabSymbol"
        CodeHost.BITBUCKET -> "bitbucketSymbol"
    }

/** Renders one chip per tag, so tags may contain any text. */
internal fun List<String>.renderLatexTags(): String = joinToString(" ") { """\cvtag{${latexEscape(it)}}""" }

internal fun Description.renderLatexBlocks(indent: Int): String = buildString {
    val pad = "    ".repeat(indent)
    for ((index, block) in blocks.withIndex()) {
        if (index > 0) appendLine()
        when (block) {
            is Paragraph -> appendLine(pad + LatexText.render(block.text))
            is Bullets -> {
                appendLine("""$pad\begin{itemize}""")
                for (item in block.items) {
                    appendLine("""$pad    \item {${LatexText.render(item)}}""")
                }
                appendLine("""$pad\end{itemize}""")
            }
        }
    }
}

internal fun latexEscape(value: String): String = LatexText.escape(value)
