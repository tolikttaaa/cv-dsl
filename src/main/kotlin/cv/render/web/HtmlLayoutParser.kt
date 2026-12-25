package cv.render.web

/**
 * Reads the [source] of one template file. [file] is its name for error messages.
 *
 * Only the tags have a meaning, everything else is written as it is. The values
 * of a CV are inserted later and never read as a template, so they can contain `{{…}}`.
 */
internal class HtmlLayoutParser(private val file: String, source: String) {
    private val tokens = tokenizeHtml(file, source).iterator()

    /** Fails if the file is empty: whatever it is the layout of would disappear from the page. */
    fun parse(scope: HtmlScope): List<HtmlNode> {
        val nodes = parse(scope, block = null)
        require(nodes.any { it !is HtmlNode.Text || it.html.isNotBlank() }) { "$file is empty" }
        return nodes
    }

    /** Reads up to the end of [block], or up to the end of the file if there is none. */
    private fun parse(scope: HtmlScope, block: HtmlToken.Tag?): List<HtmlNode> {
        val nodes = mutableListOf<HtmlNode>()
        for (token in tokens) {
            when {
                token is HtmlToken.Text -> nodes += HtmlNode.Text(token.html)
                token is HtmlToken.Tag && token.sign == HtmlToken.END -> {
                    checkEnd(token, block)
                    return nodes
                }
                token is HtmlToken.Tag -> nodes += node(token, scope, isInBlock = block != null)
            }
        }
        require(block == null) { "${block?.place}: $block has no end" }
        return nodes
    }

    private fun checkEnd(end: HtmlToken.Tag, block: HtmlToken.Tag?) {
        requireNotNull(block) { "${end.place}: $end ends no block" }
        require(end.name == block.name) { "${end.place}: $end does not end $block" }
        // Otherwise, the HTML after the block would depend on whether the block is shown.
        require(end.context == block.context) {
            "${end.place}: $block starts in ${block.context}, but ends in ${end.context}"
        }
    }

    private fun node(tag: HtmlToken.Tag, scope: HtmlScope, isInBlock: Boolean): HtmlNode {
        val value = scope.resolve(tag)
        val block = HtmlBlock.entries.find { it.sign == tag.sign }
        require(value !is HtmlValue.Omission || block == null && !isInBlock) {
            "${tag.place}: {{${tag.name}}} is valid for every CV, so it can neither be a block nor be inside one"
        }
        if (block != null) {
            val inner = if (block == HtmlBlock.REPEAT) scope.inside(value) else scope
            return HtmlNode.Block(block, value, parse(inner, tag))
        }
        checkContext(tag, value)
        return HtmlNode.Insert(value, tag.place)
    }

    /** Fails where [value] would not be shown as a part of the page or could change the HTML around it. */
    private fun checkContext(tag: HtmlToken.Tag, value: HtmlValue) {
        val context = tag.context
        val isForbidden = when (context) {
            HtmlContext.Content, is HtmlContext.Tag -> false
            is HtmlContext.Attribute -> context.isCode
            is HtmlContext.RawText -> context.isCode
            HtmlContext.Comment -> true
        }
        val problem = when {
            context is HtmlContext.Tag ->
                "can be used inside an HTML tag only in a quoted attribute, such as title=\"$tag\""
            isForbidden -> "cannot be used in $context"
            context != HtmlContext.Content && !value.isPlain -> "contains HTML, so it cannot be used in $context"
            else -> null
        }
        require(problem == null) { "${tag.place}: $tag $problem" }
    }
}
