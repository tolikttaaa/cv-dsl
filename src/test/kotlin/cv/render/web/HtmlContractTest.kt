package cv.render.web

import cv.contract.CvContract
import cv.contract.CvTypes
import cv.contract.check.ContractCheck
import cv.contract.check.ContractSamples
import cv.contract.toDocument
import cv.model.CodeHost
import cv.model.Cv
import cv.model.Organization
import cv.model.RenderTarget
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** Any template that knows the contract can show every CV. */
class HtmlContractTest {
    @Test
    fun `the built-in template implements the contract`() {
        val pages = renderSamples(WebTemplate::layouts)

        val complete = pages.getValue(ContractSamples.complete)
        assertShowsEverything(complete)
        for ((label, value) in addedFields) {
            assertContains(complete, """<span class="detail"><strong>$label:</strong> $value</span>""")
        }
        assertContains(
            complete,
            """<div class="tags"><span class="tag">Algorithms</span><span class="tag">C, C++</span>""" +
                """<span class="tag">1 ... 4</span></div>""",
        )
        assertContains(
            complete,
            """<div class="tags"><span class="tag">Research</span><span class="tag">Sums, series</span></div>""",
        )
        val minimal = pages.getValue(ContractSamples.minimal)
        assertContains(minimal, """<h3 class="work-role">Mathematician</h3>""")
        assertContains(minimal, """<h3 class="item-title">First talk</h3>""")
        assertFalse("class=\"detail" in minimal, minimal)
        assertFalse("tag" in minimal.substringAfter("<main>").replace("tagline", ""), minimal)
    }

    @Test
    fun `an unrelated template implements the contract`() {
        val pages = renderSamples(::sidebar)

        val complete = pages.getValue(ContractSamples.complete)
        assertShowsEverything(complete)
        assertContains(complete, """<p data-name="teamSize">Team size = 2</p><p data-name="budget">""")
        for ((label, value) in addedFields.drop(2)) assertContains(complete, "$label: $value")
        assertContains(complete, "<title>Lovelace, Ada (Mathematician &amp; writer)</title>")
        assertContains(complete, "Mathematician at $ENGINES in London</h3>")
        assertContains(complete, "<p><b>#Algorithms</b><b>#C, C++</b><b>#1 ... 4</b></p>")
        assertContains(complete, """<li><a href="mailto:ada@example.com">ada@example.com</a> (email)</li>""")
        assertContains(complete, "</a> (email)\n+44 20 0000 0001 (phone)\n<a")
        assertContains(complete, """<article data-type="works"><section id="experience">""")

        val minimal = pages.getValue(ContractSamples.minimal)
        assertContains(minimal, "<h3>Mathematician at Analytical Engines</h3>")
        assertContains(minimal, "<h3>Charles Babbage</h3>")
        for (leftover in listOf(" in ", " for ", "()", "#", "<p></p>", ", <", "<footer>")) {
            assertFalse(leftover in minimal, "'$leftover' in\n$minimal")
        }
    }

    @Test
    fun `every contact and code host has an icon`() {
        val contacts = ContractSamples.complete.copy(sections = ContractSamples.complete.sections.take(1))
        val page = WebTemplate.layouts().render(contacts.toDocument(RenderTarget.WEB))
        val icons = Regex("""class="contact-item"[^>]*><i class="(fa-\w+ fa-[\w-]+)"""").findAll(page)
            .map { it.groupValues[1] }.toList()

        assertEquals(contacts.social.flatten().size, icons.toSet().size, "$icons")
        assertFalse(icons.any { it.endsWith("circle") }, "$icons")
        for (host in CodeHost.entries) {
            val name = HtmlValues().organization(Organization("engine", host = host))
            assertContains(name, """<i class="fa-brands fa-${host.name.lowercase()}"""")
        }
    }

    /** Renders all samples and returns the pages. */
    private fun renderSamples(template: (CvTypes) -> HtmlTemplate): Map<Cv, String> {
        val pages = mutableMapOf<Cv, String>()
        val general = template(CvTypes.contract)
        val problems = ContractCheck.problems(general.name, general.objects.keys) {
            val document = it.toDocument(RenderTarget.WEB)
            pages[it] = template(document.types).render(document)
        }
        assertEquals(emptyList(), problems)
        assertEquals(CvContract.objectTypes.toSet(), general.objects.keys.intersect(CvContract.objectTypes.toSet()))
        return pages
    }

    private fun assertShowsEverything(page: String) {
        val text = page.replace(Regex("<[^>]*>"), "").replace(Regex("\\s+"), " ")
        for (expected in listOf(
            "Mathematician &amp; writer", "+44 20 0000 0000", "ada@example.com", "London, UK",
            "I turn algorithms into practical machines, 100% by hand.", "symbols {beyond} arithmetic",
            "Analytical Engines", "1842 – 1843", "Translated an article.", "Technical", "Bernoulli numbers", "Note G",
            "engine | GitHub", "Private study", "Charles Babbage", "Inventor", "1833 – 1852", "+44 20 0000 0001",
            "t.me/charles_babbage", "linkedin.com/in/charles-babbage", "leetcode.com/u/charles", "github.com/charles",
            "Notes on the Engine &amp; more", "Royal Society", "June 1843", "How a machine could write music.",
            "With a demonstration.", "Cards, punched",
        )) {
            assertContains(text, expected)
        }
        for (link in listOf(
            "https://example.com/a_b?c=d#e", "https://github.com/ada/engine", "mailto:charles@example.com",
            "https://example.com/society", "https://example.com/talk_1#notes",
        )) {
            assertContains(page, "href=\"$link\"")
        }
        assertContains(page, ENGINES)
    }

    private companion object {
        /** Label and value of every field that the complete sample adds, first those of the position. */
        val addedFields = listOf(
            "Team size" to "2", "Budget" to "100% {private}", "Level" to "Expert", "Pages" to "66",
            "Tutor" to "Augustus De Morgan", "Relation" to "Co-author", "Room" to "Main hall",
            "Audience" to "<strong>300</strong> people",
        )

        const val ENGINES =
            """<a href="https://example.com/engine" target="_blank" rel="noopener">Analytical Engines</a>"""

        /** A complete template that shares nothing with the built-in one. */
        fun sidebar(types: CvTypes) = HtmlTemplate("sidebar", types) { file ->
            HtmlContractTest::class.java.getResource("sidebar/$file")?.readText()
        }
    }
}
