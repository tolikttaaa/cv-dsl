package cv.render.latex

import cv.contract.ContactType
import cv.contract.toContact
import cv.model.ContactDetail
import cv.model.Referee
import cv.model.ReferencesSection
import cv.model.Social
import cv.render.ElementRenderer

/** Renders the references collection and individual referee entries. */
internal object LatexReferencesSectionRenderer : ElementRenderer<ReferencesSection, LatexRenderContext> {
    override fun render(element: ReferencesSection, context: LatexRenderContext): String = with(element) {
        buildString {
            append(renderLatexTitle(context))
            appendLine("""\begin{referees}""")
            referees.forEachIndexed { index, referee ->
                append(LatexRendererBundle.refereeRenderer.render(referee, context.entry(index)))
            }
            appendLine("""\end{referees}""")
        }
    }
}

internal object LatexRefereeRenderer : ElementRenderer<Referee, LatexRenderContext> {
    override fun render(element: Referee, context: LatexRenderContext): String = with(element) {
        buildString {
            appendLine("""    \referee[${context.markKey}]""")
            appendLine("""        {${latexEscape(name)}}""")
            appendLine("""        {${latexEscape(role)}}""")
            appendLine("""        {${company.renderLatex(emphasized = false)}} {${latexEscape(period)}}""")
            appendLine("""        {${contacts.joinToString("") { it.renderLatexLine() }}}""")
        }
    }
}

private fun ContactDetail.renderLatexLine(): String {
    val contact = toContact()
    val url = contact[ContactType.url]?.let(LatexText::escapeUrl).orEmpty()
    return """\refereecontact{\$latexSymbol}{$url}{${latexEscape(contact[ContactType.text])}}"""
}

/** `cvdsl.cls` icon alias of a contact. */
private val ContactDetail.latexSymbol: String
    get() = when (this) {
        is Social.Phone -> "mobileSymbol"
        is Social.Telegram -> "chatSymbol"
        is Social.Email -> "mailSymbol"
        is Social.LinkedIn -> "linkedinSymbol"
        is Social.LeetCode -> "leetcodeSymbol"
        is Social.GitHub -> "githubSymbol"
    }
