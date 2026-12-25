package cv.render.web

import cv.contract.ContactType
import cv.contract.ContractObject
import cv.contract.DetailType
import cv.contract.ObjectType
import cv.contract.ValueFormat
import cv.model.CodeHost
import cv.model.Description
import cv.model.Organization
import cv.model.RichText

/**
 * Writes the values of the contract as HTML.
 *
 * @param part Writes one contact or detail.
 */
internal class HtmlValues(private val part: (ContractObject) -> String = ::plainPart) : ValueFormat {
    override fun text(value: String): String = HtmlText.escape(value)

    override fun styledText(value: RichText): String = HtmlText.html(value)

    override fun blocks(value: Description): String = HtmlText.html(value)

    override fun organization(value: Organization): String {
        val host = value.host?.let { " | ${text(it.displayName)} ${icon("fa-brands", it.webIcon)}" }.orEmpty()
        val name = text(value.name) + host
        return value.url?.let { HtmlText.link(it, name) } ?: name
    }

    override fun textList(value: List<String>): String = value.joinToString(", ", transform = ::text)

    override fun objects(type: ObjectType, value: List<ContractObject>): String =
        value.joinToString("\n", transform = part)

    override fun url(value: String): String = HtmlText.escape(value)

    override fun file(value: String): String = HtmlText.escape(value)

    override fun icon(value: String): String = icon("fa-solid", webIcon(value))

    /** Writes the icon for a [ContactType.kind]. */
    fun contactIcon(kind: String): String = when (kind) {
        "phone" -> icon("fa-solid", "phone")
        "telegram" -> icon("fa-brands", "telegram")
        "email" -> icon("fa-solid", "envelope")
        "linkedin" -> icon("fa-brands", "linkedin")
        "leetcode" -> icon("fa-solid", "code")
        "github" -> icon("fa-brands", "github")
        "address" -> icon("fa-solid", "location-dot")
        else -> icon("fa-solid", DEFAULT_ICON)
    }

    private fun icon(style: String, name: String) = "<i class=\"$style fa-$name\" aria-hidden=\"true\"></i>"
}

private const val DEFAULT_ICON = "circle"

/** A contact or a detail without a layout. */
internal fun plainPart(part: ContractObject): String =
    if (part.type == DetailType) {
        "${HtmlText.escape(part[DetailType.label])}: ${HtmlText.html(part[DetailType.value])}"
    } else {
        contactLink(part)
    }

/** The text of a contact, linked if it has a URL. */
private fun contactLink(contact: ContractObject): String {
    val text = HtmlText.escape(contact[ContactType.text])
    val url = contact[ContactType.url] ?: return text
    // Other links, such as mailto:, open an application and would leave an empty tab behind.
    return if (url.startsWith("https:")) HtmlText.link(url, text) else "<a href=\"${HtmlText.escape(url)}\">$text</a>"
}

/** Name in the web version of Font Awesome for the name of a LaTeX command. */
private fun webIcon(name: String): String = when (name) {
    "faUser" -> "user"
    "faSuitcase" -> "briefcase"
    "faCode" -> "bolt"
    "faLaptop" -> "laptop-code"
    "faGraduationCap" -> "graduation-cap"
    "faUserGraduate" -> "book-open"
    "faQuoteLeft" -> "quote-left"
    "faCertificate" -> "certificate"
    "faAward" -> "award"
    "faMicrophone" -> "microphone"
    "faBook" -> "book"
    "faHandsHelping" -> "handshake-angle"
    else -> DEFAULT_ICON
}

private val CodeHost.webIcon: String
    get() = when (this) {
        CodeHost.GITHUB -> "github"
        CodeHost.GITLAB -> "gitlab"
        CodeHost.BITBUCKET -> "bitbucket"
    }
