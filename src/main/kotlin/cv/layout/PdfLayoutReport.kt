package cv.layout

import cv.model.PageFit

/** Where one tracked element landed: [pages] is `null` when it was not marked. */
internal data class LayoutPlacement(val element: LayoutElement, val pages: IntRange?) {
    /** The violated rule as a sentence, or `null` when the placement satisfies it. */
    val violation: String?
        get() = when (val fit = element.pageFit) {
            PageFit.Anywhere -> null
            PageFit.SinglePage -> when {
                pages == null -> "${element.label} must fit on a single page, but it is missing from the PDF"
                pages.first != pages.last -> "${element.label} must fit on a single page, but spans ${pages.describe()}"
                else -> null
            }
            is PageFit.OnPage -> when {
                pages == null -> "${element.label} must be on page ${fit.page}, but it is missing from the PDF"
                pages != fit.page..fit.page ->
                    "${element.label} must fit on page ${fit.page}, but occupies ${pages.describe()}"
                else -> null
            }
        }
}

/** An [element] that is cut off at the end of [page], because the page cannot break inside it. */
internal data class CutOffElement(val element: LayoutElement, val page: Int) {
    val message: String get() = "${element.label} does not fit on page $page, so its end is cut off"
}

/**
 * The compiled PDF checked against its [LayoutManifest]: the page count, where
 * every tracked element landed, what is cut off, and the rules that do not hold.
 */
internal class PdfLayoutReport(
    val pageCount: Int?,
    val maxPages: Int?,
    val placements: List<LayoutPlacement>,
    val cutOff: List<CutOffElement> = emptyList(),
) {
    /** Everything that is wrong with the PDF: missing content first, then the [violations]. */
    val problems: List<String>
        get() = cutOff.map { it.message } + violations

    /** Every violated rule, page limit first. */
    val violations: List<String>
        get() = listOfNotNull(pageLimitViolation) + placements.mapNotNull { it.violation }

    private val pageLimitViolation: String?
        get() = when {
            maxPages == null -> null
            pageCount == null -> "The PDF is limited to ${pages(maxPages)}, but its page count was not recorded"
            pageCount > maxPages -> "The PDF has $pageCount pages, but is limited to $maxPages"
            else -> null
        }

    private val ruleCount: Int
        get() = (if (maxPages != null) 1 else 0) + placements.count { it.element.pageFit != PageFit.Anywhere }

    /** One-line outcome for the build log. */
    val summary: String
        get() {
            val length = pageCount?.let(::pages) ?: "unknown page count"
            val failed = violations.size
            val rules = when {
                ruleCount == 0 -> "no page rules declared"
                failed == 0 -> "all $ruleCount page rules hold"
                else -> "$failed of $ruleCount page rules violated"
            }
            return listOfNotNull("PDF layout: $length", "content cut off".takeIf { cutOff.isNotEmpty() }, rules)
                .joinToString()
        }

    /** Human-readable report: the summary, then one line per tracked element. */
    fun render(): String = buildString {
        appendLine(summary)
        problems.forEach { appendLine("  ✗ $it") }
        appendLine()
        val rows = placements.map { placement ->
            Triple(placement.pages?.describe() ?: "missing", placement.element.pageFit.describe(), placement)
        }
        val pagesWidth = rows.maxOfOrNull { it.first.length } ?: 0
        val ruleWidth = rows.maxOfOrNull { it.second.length } ?: 0
        for ((pages, rule, placement) in rows) {
            val isFine = placement.violation == null && cutOff.none { it.element == placement.element }
            val status = if (isFine) " " else "✗"
            appendLine("$status ${pages.padEnd(pagesWidth)}  ${rule.padEnd(ruleWidth)}  ${placement.element.label}")
        }
    }

    companion object {
        private val overfullPage = Regex("""Overfull \\vbox .* while \\output is active""")

        /**
         * Locates every element of [manifest] in [marks].
         *
         * @param log Output of LuaLaTeX, which says whether a page is too short for its content.
         */
        fun of(manifest: LayoutManifest, marks: PageMarks, log: Sequence<String> = emptySequence()) = PdfLayoutReport(
            pageCount = marks.pageCount,
            maxPages = manifest.maxPages,
            placements = manifest.elements.map { LayoutPlacement(it, marks.span(it.key)) },
            cutOff = cutOff(manifest, marks.cutOff(hasOverfullPage = log.any(overfullPage::containsMatchIn))),
        )

        /** If several entries of a section are cut off, then the section stays together, so it is named instead. */
        private fun cutOff(manifest: LayoutManifest, marks: List<PageMark>): List<CutOffElement> {
            val elements = manifest.elements.associateBy { it.key }
            return marks.groupBy { it.page to LayoutKeys.section(it.key) }.mapNotNull { (place, sectionMarks) ->
                val (page, section) = place
                val entry = sectionMarks.map { it.key }.distinct().singleOrNull()
                (elements[entry] ?: elements[section])?.let { CutOffElement(it, page) }
            }
        }
    }
}

/** [count] with the matching form of "page": `1 page`, `2 pages`. */
internal fun pages(count: Int): String = if (count == 1) "1 page" else "$count pages"

private fun IntRange.describe(): String = if (first == last) "page $first" else "pages $first–$last"

private fun PageFit.describe(): String = when (this) {
    PageFit.Anywhere -> "-"
    PageFit.SinglePage -> "single page"
    is PageFit.OnPage -> "on page $page"
}
