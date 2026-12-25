package cv.render.latex

import cv.contract.ContractObject
import cv.contract.ContractSection
import cv.contract.CvContract
import cv.contract.CvDocument
import cv.layout.LayoutKeys
import cv.model.Cv
import java.math.BigDecimal

/**
 * Writes `cv.tex`: the document class, which is the template, and the data
 * outside the sections. It contains no layout.
 *
 * @param settings Print settings from [latexSettings].
 */
internal fun CvDocument.renderLatexDocument(settings: List<Pair<String, String>>): String = buildString {
    // Only the types that the PDF shows: nobody expects the name of a hidden one in the sources.
    val ownTypes = sections.map { it.type }.distinct().filter { type -> types.own.any { it.typeName == type } }
    appendLine("""\documentclass[localFont,alternative]{cvdsl}""")
    appendLine("""\usepackage{cvdsl-base}""")
    appendLine("""\cvdslContract{${CvContract.VERSION}}""")
    appendCommand("cvdslSettings", settings.latexFields())
    appendCommand("cvdslDocument", fields.latexFields())
    if (contacts.isNotEmpty()) appendCommand("cvdslContacts", contacts.joinToString("\n", transform = ::contactRow))
    if (ownTypes.isNotEmpty()) appendLine("""\cvdslOwnTypes{${ownTypes.joinToString(",")}}""")
    appendLine("""\cvdslSections{${sections.joinToString(",") { it.id }}}""")
    appendLine("""\begin{document}""")
    appendLine("""\cvdslRender""")
    appendLine("""\end{document}""")
}

/** Settings of the PDF that are not part of the contract, because only some templates can use them. */
internal fun Cv.latexSettings(): List<Pair<String, String>> = listOfNotNull(
    pdf.fontSize?.let { "fontSize" to "${it.toLatexPoints()}pt" },
    photo?.let { "photoSize" to it.size },
    if (hyphenation) null else "hyphenation" to "false",
)

/** Writes the file of one section. The keys of its objects match the [cv.layout.LayoutManifest]. */
internal fun ContractSection.renderLatexSection(): String = buildString {
    appendLine("""\cvdslSection{$id}{""")
    appendLine(fields.latexFields().indented())
    appendLine("}{%")
    objects.forEachIndexed { index, element ->
        // The comments keep line ends between objects from becoming spaces.
        if (index in pageBreaks) appendLine(LatexValues.PAGE_BREAK.indented())
        appendLine("""\cvdslObject{${LayoutKeys.entry(id, index)}}{${element.type}}{""".indented())
        appendLine(element.latexFields().indented().indented())
        appendLine("}%".indented())
    }
    appendLine("}")
}

private fun contactRow(row: List<ContractObject>): String =
    "{\n${row.joinToString("\n") { "{ ${it.inlineLatexFields()} }" }.indented()}\n}"

private fun StringBuilder.appendCommand(name: String, content: String) {
    appendLine("""\$name{""")
    if (content.isNotEmpty()) appendLine(content.indented())
    appendLine("}")
}

/** Formats a point size without a redundant fraction: `9.0` → `9`, `9.5` → `9.5`. */
private fun Double.toLatexPoints(): String = BigDecimal.valueOf(this).stripTrailingZeros().toPlainString()
