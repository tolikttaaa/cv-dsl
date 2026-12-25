package cv.render.web

import cv.contract.ContactType
import cv.contract.toContact
import cv.model.ContactDetail
import cv.model.Referee
import cv.model.ReferencesSection
import cv.render.ElementRenderer

/** Renders the references collection and individual referee cards. */
internal object WebReferencesSectionRenderer : ElementRenderer<ReferencesSection, WebRenderContext> {
    override fun render(element: ReferencesSection, context: WebRenderContext): String = with(element) {
        renderTitle() +
            "<div class=\"ref-grid\">${referees.joinToString("") { WebRendererBundle.refereeRenderer.render(it, context) }}</div>"
    }
}

internal object WebRefereeRenderer : ElementRenderer<Referee, WebRenderContext> {
    override fun render(element: Referee, context: WebRenderContext): String = with(element) {
        val place = listOf(company.renderWeb(emphasized = false), h(period)).filter(String::isNotBlank)
        val details = listOf(h(role), place.joinToString(" · ")).filter(String::isNotBlank).map { "<div>$it</div>" }
        """
            |<div class="ref-card">
            |  <div class="ref-name">${h(name)}</div>
            |  <div class="ref-detail">
            |    ${details.joinToString("\n    ")}
            |    ${contacts.joinToString("") { it.renderWebLine() }}
            |  </div>
            |</div>
        """.trimMargin()
    }
}

private fun ContactDetail.renderWebLine(): String {
    val contact = toContact()
    val text = h(contact[ContactType.text])
    val url = contact[ContactType.url] ?: return "<div>$text</div>"
    val target = if (url.startsWith("https:")) " target=\"_blank\" rel=\"noopener\"" else ""
    return "<div><a href=\"${h(url)}\"$target>$text</a></div>"
}
