package cv.layout

/**
 * One `\cvdslMark` in the compiled PDF.
 *
 * @property key The marked element.
 * @property page Its page, starting at 1.
 * @property toTextEnd Distance in points down to the end of the text area. Negative if the mark is below it.
 * @property toPaperEnd Distance in points down to the end of the paper. Negative if the mark is not on the paper.
 */
internal data class PageMark(val key: String, val page: Int, val toTextEnd: Double, val toPaperEnd: Double)

/**
 * All marks recorded while LuaLaTeX shipped out the document, parsed from
 * `<jobname>.pagemarks`.
 *
 * @property pageCount Total number of pages, or `null` when the document did
 *   not finish writing the file.
 */
internal class PageMarks(val pageCount: Int?, private val marks: List<PageMark>) {

    /**
     * First to last page occupied by the element keyed [key] together with its
     * nested entries, or `null` when nothing of it was marked.
     */
    fun span(key: String): IntRange? {
        val pages = marks.filter { LayoutKeys.isWithin(it.key, key) }.map { it.page }
        return if (pages.isEmpty()) null else pages.min()..pages.max()
    }

    /**
     * Marks of content that is cut off at the end of a page. A template can put
     * something below the text area on purpose, so such a mark counts only if
     * TeX also reports an [overfull page][hasOverfullPage].
     */
    fun cutOff(hasOverfullPage: Boolean): List<PageMark> =
        marks.filter { it.toPaperEnd < 0 || hasOverfullPage && it.toTextEnd < -LINE_DEPTH }

    companion object {
        /** File extension LuaLaTeX writes the marks under, next to the PDF. */
        const val EXTENSION = "pagemarks"

        private const val MARK = "mark"
        private const val PAGES = "pages"
        private const val MARK_FIELDS = 5
        private const val PAGES_FIELDS = 2

        /** The part of the last line that TeX lets reach below the text area (`\maxdepth`), in points. */
        private const val LINE_DEPTH = 5.0

        /** Parses `mark <key> <page> <to text end> <to paper end>` lines and the trailing `pages <count>` line. */
        fun parse(text: String): PageMarks {
            var pageCount: Int? = null
            val marks = mutableListOf<PageMark>()
            for (line in text.lineSequence().map(String::trim).filter(String::isNotEmpty)) {
                val fields = line.split(Regex("\\s+"))
                when {
                    fields.first() == MARK && fields.size == MARK_FIELDS -> marks += parseMark(fields.drop(1), line)
                    fields.first() == PAGES && fields.size == PAGES_FIELDS ->
                        pageCount = fields[1].toIntOrNull() ?: malformed(line)
                    else -> malformed(line)
                }
            }
            return PageMarks(pageCount, marks)
        }

        private fun parseMark(fields: List<String>, line: String): PageMark {
            val (key, page, toTextEnd, toPaperEnd) = fields
            return PageMark(
                key = key,
                page = page.toIntOrNull() ?: malformed(line),
                toTextEnd = toTextEnd.removeSuffix("pt").toDoubleOrNull() ?: malformed(line),
                toPaperEnd = toPaperEnd.removeSuffix("pt").toDoubleOrNull() ?: malformed(line),
            )
        }

        private fun malformed(line: String): Nothing =
            throw IllegalArgumentException("Malformed page mark line: $line")
    }
}
