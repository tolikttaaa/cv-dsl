package cv.render.latex

import cv.contract.ContractObject
import cv.contract.DetailType
import cv.contract.ObjectType
import cv.contract.ValueFormat
import cv.model.Bullets
import cv.model.Description
import cv.model.Organization
import cv.model.Paragraph
import cv.model.RichText

/**
 * Writes the values of the contract as LaTeX. Apart from standard LaTeX and the
 * icons of `fontawesome5`, it uses only commands of `cvdsl-base.sty`.
 */
internal object LatexValues : ValueFormat {
    /** Marks a place where the page can break. */
    const val PAGE_BREAK = """\cvdslAllowPageBreak"""

    override fun text(value: String): String = LatexText.escape(value)

    override fun styledText(value: RichText): String = LatexText.render(value)

    override fun blocks(value: Description): String = value.blocks
        .map { block ->
            when (block) {
                is Paragraph -> styledText(block.text)
                is Bullets -> list(block)
            }
        }
        .withPageBreaks(value.pageBreaks)
        .joinToString("\n\n")

    /** The command only works between paragraphs, so an item before it has to end its paragraph. */
    private fun list(value: Bullets): String = value.items
        .map { """\item {${styledText(it)}}""" }
        .withPageBreaks(value.pageBreaks)
        .joinToString("\n", prefix = "\\begin{itemize}\n", postfix = "\n\\end{itemize}") {
            if (it == PAGE_BREAK) "\n$INDENT$it" else INDENT + it
        }

    /** Adds a command at every place where the page can break. Each place is the number of parts before it. */
    private fun List<String>.withPageBreaks(places: Set<Int>): List<String> =
        flatMapIndexed { index, part -> if (index in places) listOf(PAGE_BREAK, part) else listOf(part) }

    override fun organization(value: Organization): String {
        val host = value.host?.let { """\cvdslCodeHost{${it.name.lowercase()}}{${text(it.displayName)}}""" }.orEmpty()
        val name = text(value.name) + host
        return value.url?.let { """\cvdslLink{${url(it)}}{$name}""" } ?: name
    }

    override fun textList(value: List<String>): String =
        value.joinToString("", prefix = """\cvdslItems{""", postfix = "}") { "{${text(it)}}" }

    override fun objects(type: ObjectType, value: List<ContractObject>): String {
        val command = if (type == DetailType) """\cvdslDetailList""" else """\cvdslContactList"""
        return value.joinToString("", prefix = "$command{", postfix = "}") { "{ ${it.inlineLatexFields()} }" }
    }

    override fun url(value: String): String = LatexText.escapeUrl(value)

    override fun file(value: String): String = value

    override fun icon(value: String): String = "\\$value"
}

/** Writes the fields of this object on one line. */
internal fun ContractObject.inlineLatexFields(): String =
    write(LatexValues).joinToString(", ") { (name, value) -> "$name = {$value}" }

/** Writes the fields of this object on lines of their own. */
internal fun ContractObject.latexFields(): String = write(LatexValues).latexFields()

/** Writes named values, which must already be LaTeX, on lines of their own. */
internal fun List<Pair<String, String>>.latexFields(): String = joinToString("\n") { (name, value) ->
    if ('\n' in value) "$name = {\n${value.indented()}\n}," else "$name = {$value},"
}

private const val INDENT = "  "

/** Indents all lines but the empty ones, which separate paragraphs. */
internal fun String.indented(): String = lines().joinToString("\n") { if (it.isBlank()) "" else INDENT + it }
