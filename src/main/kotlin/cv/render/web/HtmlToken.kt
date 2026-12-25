package cv.render.web

/** A piece of a template file. */
internal sealed interface HtmlToken {
    /** HTML that is written as it is. */
    class Text(val html: String) : HtmlToken

    /**
     * A tag such as `{{role}}` or `{{#tags}}`.
     *
     * @property sign What the tag does: the sign of an [HtmlBlock], [END], or empty to insert a value.
     * @property name What it refers to.
     * @property place File and line for error messages.
     * @property context Where it stands in the HTML.
     */
    class Tag(val sign: String, val name: String, val place: String, val context: HtmlContext) : HtmlToken {
        override fun toString(): String = "{{$sign$name}}"
    }

    companion object {
        /** Sign of a tag that ends a block. */
        const val END = "/"
    }
}

private const val COMMENT = "!"
private val signs = HtmlBlock.entries.map { it.sign } + HtmlToken.END + COMMENT

/**
 * Splits the [source] of a template file into its text and its tags. [file] is
 * its name for error messages.
 *
 * Comments, `{{! … }}`, are left out. If a comment or the start or the end of a
 * block is alone on its line, the whole line is left out, so it leaves no empty line.
 *
 * The file has to end in the text of the page, because other HTML follows it.
 */
internal fun tokenizeHtml(file: String, source: String): List<HtmlToken> = buildList {
    var position = 0
    val html = StringBuilder()
    while (true) {
        val start = source.indexOf("{{", position)
        if (start < 0) break
        val place = "$file:${source.lineNumber(start)}"
        val end = source.indexOf("}}", start)
        require(end >= 0) { "$place: \"{{\" is not closed by \"}}\"" }
        val content = source.substring(start + 2, end).trim()
        val sign = content.take(1).takeIf(signs::contains).orEmpty()
        val line = if (sign.isEmpty()) null else source.lineOfOnly(start, end + 2)

        val text = source.substring(position, line?.first ?: start)
        add(HtmlToken.Text(text))
        html.append(text)
        if (sign != COMMENT) add(HtmlToken.Tag(sign, content.removePrefix(sign).trim(), place, contextAfter(html)))
        position = line?.let { it.last + 1 } ?: (end + 2)
    }
    val text = source.substring(position)
    add(HtmlToken.Text(text))
    val context = contextAfter(html.append(text))
    require(context == HtmlContext.Content) { "$file: The file ends inside $context" }
}

private fun String.lineNumber(index: Int): Int = substring(0, index).count { it == '\n' } + 1

/** The line from [start] to [end], including its line break, if it contains nothing else. */
private fun String.lineOfOnly(start: Int, end: Int): IntRange? {
    val first = lastIndexOf('\n', start) + 1
    val last = indexOf('\n', end).takeIf { it >= 0 } ?: lastIndex
    val isAlone = substring(first, start).isBlank() && substring(end, last + 1).isBlank()
    return if (isAlone) first..last else null
}
