package cv.render.web

/** A place in the HTML of a template. It decides which values can be inserted there. */
internal sealed interface HtmlContext {
    /** Between the elements. Every value is fine here. */
    data object Content : HtmlContext {
        override fun toString() = "the text of the page"
    }

    /** Inside `<…>` but not in a quoted attribute. [element] is the name of the tag, `/p` for an end tag. */
    data class Tag(val element: String) : HtmlContext {
        override fun toString() = "the HTML tag <$element>"
    }

    /** In the quoted value of the attribute [name] of [tag]. */
    data class Attribute(val name: String, val quote: String, val tag: Tag) : HtmlContext {
        /** Whether the browser reads the value again as JavaScript or HTML, which undoes the escaping. */
        val isCode: Boolean get() = name.startsWith("on") || name == "srcdoc"

        override fun toString() = "the attribute \"$name\""
    }

    /** In an [element] that contains only text. */
    data class RawText(val element: String) : HtmlContext {
        /** Whether the text is something else than a text of the page. */
        val isCode: Boolean get() = element in codeElements

        override fun toString() = "<$element>"
    }

    /** In `<!-- … -->`. */
    data object Comment : HtmlContext {
        override fun toString() = "an HTML comment"
    }
}

private const val COMMENT_START = "<!--"
private val codeElements = setOf("script", "style", "iframe")
private val rawTextElements = codeElements + setOf("title", "textarea")

// A "<" before anything else than a name is text. At the very end, a value could follow and become the name.
private val contentEnd = Regex("""$COMMENT_START|<[/!?]?[a-zA-Z][^\s/>]*|<(?:[/?]|!-?)?\z""")

// The start of a quoted attribute, a whole attribute without quotes, or the end of the tag.
private val tagEnd = Regex("""([^\s=>"'/]*)\s*=\s*(["'])|=\s*[^\s"'>][^\s>]*|/?>""")
private val commentEnd = Regex("-->")

/** What ends this context. */
private val HtmlContext.end: Regex
    get() = when (this) {
        HtmlContext.Content -> contentEnd
        is HtmlContext.Tag -> tagEnd
        is HtmlContext.Attribute -> Regex(quote)
        is HtmlContext.RawText -> Regex("""</$element(?=[\s/>])""", RegexOption.IGNORE_CASE)
        HtmlContext.Comment -> commentEnd
    }

/**
 * The context at the end of [html], which is everything from the start of a file.
 * A part of it is not enough, because a tag of the template can split a name.
 */
internal fun contextAfter(html: CharSequence): HtmlContext {
    var context: HtmlContext = HtmlContext.Content
    var isInSvg = false
    var position = 0
    while (true) {
        val end = context.end.find(html, position) ?: return context
        position = end.range.last + 1
        context = when (context) {
            HtmlContext.Content -> {
                val tag = HtmlContext.Tag(end.value.drop(1).lowercase())
                if (tag.element == "svg" || tag.element == "/svg") isInSvg = tag.element == "svg"
                if (end.value == COMMENT_START) HtmlContext.Comment else tag
            }
            is HtmlContext.Tag -> context.next(end, isInSvg)
            is HtmlContext.Attribute -> context.tag
            is HtmlContext.RawText -> HtmlContext.Tag("/${context.element}")
            HtmlContext.Comment -> HtmlContext.Content
        }
    }
}

/** The context after [end], which was found in this tag. */
private fun HtmlContext.Tag.next(end: MatchResult, isInSvg: Boolean): HtmlContext {
    val (name, quote) = end.destructured
    // Only SVG has empty elements such as <title/>. In HTML, the slash means nothing.
    val isEmpty = isInSvg && end.value == "/>"
    return when {
        quote.isNotEmpty() -> HtmlContext.Attribute(name.lowercase(), quote, tag = this)
        !end.value.endsWith(">") -> this
        element in rawTextElements && !isEmpty -> HtmlContext.RawText(element)
        else -> HtmlContext.Content
    }
}
