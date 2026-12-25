package cv.render.web

import cv.contract.check.ContractSamples
import cv.dsl.CvBuilder
import cv.model.Cv
import cv.model.Organization
import cv.model.RenderScope
import cv.model.RenderTarget
import cv.testing.Browser
import cv.testing.namedCv
import org.junit.jupiter.api.io.TempDir
import org.openqa.selenium.Keys
import java.nio.file.Path
import kotlin.io.path.copyTo
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Uses the generated page in a real browser. See [Browser] for when it is skipped. */
class WebPageTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `without JavaScript the page shows all sections and the download`() = browse {
        openWithoutJavaScript()

        assertEquals(sections, visible(".portfolio-section").map { it.getDomAttribute("id") })
        assertEquals(1, visible("a[download]").size)
        assertEquals(sections.map { "#$it" }, visible("nav a").map { it.getDomAttribute("href") })
        assertEquals(emptyList(), visible("button").map { it.text })
        assertEquals(emptyList(), accessibilityProblems())
    }

    @Test
    fun `the printed page is the whole CV without the navigation`() = browse {
        open("#skills")
        val text = printedText()
        for (expected in listOf("Ada Lovelace", "I turn algorithms", "Mathematician", "Bernoulli numbers", "Note G")) {
            assertContains(text, expected)
        }
        assertContains(text, "Charles Babbage")
        for (control in listOf("Previous", "Next", "Portfolio", "Download", "Generated from")) {
            assertFalse(control in text, "'$control' in\n$text")
        }

        click("[data-view=pdf]")
        assertEquals(text, printedText())
    }

    @Test
    fun `contacts and photo do not depend on a summary`() {
        val none: CvBuilder.() -> Unit = {}
        val hidden: CvBuilder.() -> Unit = {
            summary("About", "faUser", scope = RenderScope.except(RenderTarget.WEB)) { paragraph("Text.") }
        }
        val one: CvBuilder.() -> Unit = { summary("About", "faUser") { paragraph("Text.") } }
        val two: CvBuilder.() -> Unit = {
            one()
            summary("Hobbies", "faBook", id = "hobbies") { paragraph("Music.") }
        }
        val summaries = mapOf(
            none to listOf("Contact", "Skills"),
            hidden to listOf("Contact", "Skills"),
            one to listOf("About", "Skills"),
            two to listOf("About", "Hobbies", "Skills"),
        )
        for ((summary, pages) in summaries) {
            val cv = namedCv {
                photo("photo.png")
                social { row { email("ada@example.com"); address("London") } }
                summary()
                skills("Skills", "faCode") { entry("Technical", listOf("Algorithms")) }
            }
            browse(cv) {
                resize(width = 1000, height = 300)
                open()
                assertEquals(pages, visible("nav a").map { it.text })
                assertProfile(shown = 1)
                assertEquals(1, Regex("London").findAll(printedText()).count())
                assertEquals(emptyList(), accessibilityProblems())
                open("#skills")
                assertProfile(shown = 0)
                assertShows("skills")

                openWithoutJavaScript()
                assertProfile(shown = 1)
            }
        }
    }

    @Test
    fun `without a summary the contacts have a page of their own`() {
        val cv = namedCv {
            social { row { address("London") } }
            skills("Skills", "faCode") { entry("Technical", listOf("Algorithms")) }
            summary("About", "faUser") { paragraph("Text.") }
        }
        browse(cv) {
            open()
            assertEquals(emptyList(), shown())
            assertEquals(listOf("Contact"), visible("nav a[aria-current=true]").map { it.text })

            press(Keys.ARROW_RIGHT)
            waitUntilShown("skills")
            click(".prev-btn")
            waitUntil("contacts") { visible(".contact-list").size == 1 }
            assertEquals(emptyList(), shown())

            click("nav a[href='#summary']")
            waitUntilShown("summary")
            assertEquals(0, visible(".contact-list").size)
            click("nav a[href='#']")
            waitUntil("contacts") { visible(".contact-list").size == 1 }
            assertEquals(true, script("return document.activeElement.matches('.profile')"))
        }
    }

    @Test
    fun `a CV without contacts and photo starts with its first section`() {
        browse(namedCv { skills("Skills", "faCode") { entry("Technical", listOf("Algorithms")) } }) {
            open()
            assertShows("skills")
            assertEquals(listOf("Skills"), visible("nav a").map { it.text })
        }
    }

    @Test
    fun `a page opens at the top although the contacts are above the summary`() = browse {
        resize(width = 1000, height = 300)
        open("#summary")
        assertShows("summary")
        assertEquals(0, scrolled())
    }

    /** Whether the document has the contacts and the photo once, and how often they are [shown]. */
    private fun Browser.assertProfile(shown: Int) {
        assertEquals(1L, script("return document.querySelectorAll('a[href=\"mailto:ada@example.com\"]').length"))
        assertEquals(1L, script("return document.images.length"))
        assertEquals(listOf(shown, shown), listOf(".contact-list", ".profile-photo").map { visible(it).size })
    }

    @Test
    fun `only a summary at the start has no visible title`() {
        val cv = namedCv {
            summary("About", "faUser") { paragraph("Text.") }
            summary("Hobbies", "faBook", id = "hobbies") { paragraph("Music.") }
        }
        browse(cv) {
            openWithoutJavaScript()
            val heights = listOf("#summary h2", "#hobbies h2").map { visible(it).single().size.height }
            assertEquals(1, heights.first())
            assertTrue(heights.last() > 1)
        }
    }

    @Test
    fun `an e-mail link does not open a new tab`() = browse {
        openWithoutJavaScript()
        for (area in listOf(".contact-list", ".ref-card")) {
            val targets = visible("$area a").associate {
                it.getDomAttribute("href").orEmpty().substringBefore(":") to it.getDomAttribute("target")
            }
            assertEquals(mapOf("mailto" to null, "https" to "_blank"), targets, area)
        }
        // The whole line of a contact is the link.
        assertEquals(
            true,
            script(
                """
                const box = document.querySelector('.contact-item:has(a)').getBoundingClientRect();
                return document.elementFromPoint(box.right - 5, box.top + 5).matches('.contact-item a');
                """.trimIndent(),
            ),
        )
    }

    @Test
    fun `linked names of organizations are bold`() = browse {
        openWithoutJavaScript()
        for (link in listOf(".work-sub a", ".project-sub a", ".edu-desc a")) {
            val weight = visible(link).first().getCssValue("font-weight").toInt()
            assertTrue(weight >= BOLD, "$link: $weight")
        }
    }

    @Test
    fun `the address names the section`() = browse {
        open()
        assertShows("summary")

        click("nav a[href='#projects']")
        waitUntilShown("projects")
        assertEquals("#projects", hash)
        click(".next-btn")
        waitUntilShown("education")

        back()
        waitUntilShown("projects")
        back()
        waitUntilShown("summary")
        forward()
        waitUntilShown("projects")

        open("#skills")
        assertShows("skills")
    }

    @Test
    fun `an unknown address shows the first section`() = browse {
        open("#unknown")
        assertShows("summary")

        click("nav a[href='#projects']")
        waitUntilShown("projects")
        back()

        waitUntilShown("summary")
        assertEquals("#unknown", hash)
    }

    @Test
    fun `going back leaves the view of the PDF`() = browse {
        open()
        click("nav a[href='#projects']")
        waitUntilShown("projects")
        click("[data-view=pdf]")
        assertEquals(0, visible(".portfolio-section").size)

        back()

        waitUntilShown("summary")
    }

    @Test
    fun `left and right switch sections, and up and down scroll`() = browse(longCv) {
        resize(width = 1000, height = 500)
        open()
        assertTrue(scrollWith(Keys.ARROW_DOWN) > 0)
        assertEquals(0, scrollWith(Keys.ARROW_UP))
        assertEquals("", hash)

        press(Keys.ARROW_RIGHT)
        waitUntilShown("experience")
        // The focus is in the section now, so this time the browser scrolls.
        assertTrue(scrollWith(Keys.ARROW_DOWN) > 0)
        assertShows("experience")

        press(Keys.ARROW_LEFT)
        waitUntilShown("summary")
        assertEquals(0, scrolled())
        press(Keys.ARROW_LEFT)
        press(Keys.ALT, Keys.ARROW_RIGHT)
        // The address changes at once, and the section a moment later.
        assertEquals("#summary", hash)
    }

    @Test
    fun `the keyboard reaches the navigation and continues in the section`() = browse {
        open()
        focus("nav a[href='#skills']")
        press(Keys.TAB)
        assertEquals("#projects", script("return document.activeElement.getAttribute('href')"))
        assertEquals("solid", script("return getComputedStyle(document.activeElement).outlineStyle"))

        press(Keys.ENTER)

        waitUntilShown("projects")
        assertEquals("projects", script("return document.activeElement.id"))
        assertEquals(listOf("#projects"), visible("nav a[aria-current=true]").map { it.getDomAttribute("href") })

        focus(".next-btn")
        press(Keys.ENTER)
        waitUntilShown("education")
        assertEquals(true, script("return document.activeElement.matches('.next-btn')"))
    }

    @Test
    fun `the menu of narrow screens is reachable only while it is open`() = browse {
        resize(width = 600, height = 800)
        open()
        assertEquals(0, visible("nav a").size)
        focus("nav a")
        assertEquals("BODY", script("return document.activeElement.tagName"))

        click(".menu-btn")
        waitUntil("open menu") { visible("nav a").size == sections.size }
        assertEquals("true", visible(".menu-btn").single().getDomAttribute("aria-expanded"))
        assertEquals(emptyList(), accessibilityProblems())

        press(Keys.ESCAPE)
        waitUntil("closed menu") { visible("nav a").isEmpty() }
        assertEquals(true, script("return document.activeElement.matches('.menu-btn')"))
    }

    @Test
    fun `the menu closes when the section or the view changes`() = browse {
        resize(width = 600, height = 800)
        open()
        click(".menu-btn")
        waitUntil("open menu") { visible("nav a").size == sections.size }

        press(Keys.ARROW_RIGHT)

        waitUntilShown("experience")
        waitUntil("closed menu") { visible("nav a").isEmpty() }
        assertEquals("false", visible(".menu-btn").single().getDomAttribute("aria-expanded"))

        click(".menu-btn")
        waitUntil("open menu") { visible("nav a").size == sections.size }
        click("[data-view=pdf]")
        assertEquals(0, visible(".sidebar-overlay").size)
    }

    @Test
    fun `the keyboard does not reach the content behind the open menu`() = browse {
        resize(width = 600, height = 800)
        open()
        click(".menu-btn")
        waitUntil("open menu") { visible("nav a").size == sections.size }

        focus("nav a:last-of-type")
        press(Keys.TAB)
        assertEquals(false, script("return document.activeElement.matches('.content-area *, footer *')"))

        // On a wide screen the menu is the sidebar again and covers nothing.
        resize(width = 1400, height = 800)
        waitUntil("usable content") { focus(".next-btn") == true }
    }

    @Test
    fun `the menu can be opened from the view of the PDF`() = browse {
        resize(width = 600, height = 800)
        open()
        click("[data-view=pdf]")

        click(".menu-btn")

        waitUntil("open menu") { visible("nav a").size == sections.size }
        assertShows("summary")
    }

    @Test
    fun `the view of the PDF tries again after an error`() = browse {
        runBeforePage(failingPdfJs)
        open()
        click("[data-view=pdf]")
        waitUntil("error message") { visible(".pdf-error a[href='cv.pdf']").size == 1 }

        click("[data-view=portfolio]")
        click("[data-view=pdf]")

        waitUntil("page") { visible(".pdf-page canvas").size == 1 }
        assertEquals(0, visible(".pdf-error").size)
    }

    @Test
    fun `the focus outline is never cut off and has enough contrast`() = browse {
        for (width in listOf(1400, 600)) {
            resize(width, height = 1000)
            for (section in sections) {
                open("#$section")
                assertEquals(emptyList<Any>(), script(badOutlines), "$section at $width px")
            }
            click("[data-view=pdf]")
            waitUntil("PDF view") { visible(".pdf-error").size == 1 }
            assertEquals(emptyList<Any>(), script(badOutlines), "PDF view at $width px")
        }
        click(".menu-btn")
        waitUntil("open menu") { visible("nav a").size == sections.size }
        assertEquals(emptyList<Any>(), script(badOutlines), "menu")
    }

    @Test
    fun `long words stay inside their card`() = browse(longWords) {
        for (width in listOf(1400, 1000, 500)) {
            resize(width, height = 1000)
            openWithoutJavaScript()
            assertEquals(emptyList<Any>(), script(overflowingText), "$width px")
        }
        // The width of an A4 page without its margins.
        resize(width = 680, height = 1000)
        open()
        emulatePrinter()
        assertEquals(emptyList<Any>(), script(overflowingText), "printed")
    }

    @Test
    fun `the page has a title and a recognizable download on very narrow screens`() = browse {
        emulateScreen(width = 320, height = 700)
        open()
        assertEquals(emptyList(), accessibilityProblems())

        openWithoutJavaScript()
        assertEquals("PDF", visible("a[download]").single().text)
        assertEquals(emptyList(), accessibilityProblems())
    }

    @Test
    fun `no section and no view has accessibility problems`() {
        for (cv in ContractSamples.all.values) browse(cv) {
            for (section in cv.sections) {
                open("#${section.id}")
                assertShows(section.id)
                assertEquals(emptyList(), accessibilityProblems(), section.id)
            }
            click("[data-view=pdf]")
            waitUntil("PDF view") { visible(".pdf-error").size == 1 }
            assertEquals(emptyList(), accessibilityProblems(), "PDF view")
        }
    }

    @Test
    fun `the page of the simple example has no accessibility problems`() {
        example.main(arrayOf(directory.toString(), "web"))
        Browser.open(directory.resolve("build/web")).use { browser ->
            browser.open()
            val addresses = browser.visible("nav a").map { checkNotNull(it.getDomAttribute("href")) }
            assertTrue(addresses.size > 1)
            for (address in addresses) {
                browser.open(address)
                browser.assertShows(address.removePrefix("#"))
                assertEquals(emptyList(), browser.accessibilityProblems(), address)
            }
        }
    }

    private val sections = ContractSamples.complete.sections.map { it.id }

    /** Its sections are higher than a small window. */
    private val longCv = namedCv {
        summary("Summary", "faUser") { repeat(PARAGRAPHS) { paragraph("A paragraph of the summary. ".repeat(20)) } }
        experience("Experience", "faSuitcase", id = "experience") {
            repeat(PARAGRAPHS) { work("Role $it", Organization("Company"), "City", "2020") {} }
        }
    }

    /** Every text that can be long is one long word. */
    private val longWords = "Donaudampfschifffahrtsgesellschaft".let { word ->
        val organization = Organization(word, "https://example.com")
        namedCv {
            photo("photo.png")
            social {
                row {
                    email("$word@engineering.example.org")
                    phone(word)
                    telegram(word + word)
                    linkedin(word + word)
                    github(word + word)
                    leetcode(word + word)
                    address(word + word)
                }
            }
            summary(word, "faUser") { paragraph(word + word) }
            experience(word, "faSuitcase", id = "experience") {
                work(word + word, organization, word, "2020 – 2024", listOf(word + word)) {
                    bullets { item(word + word) }
                }
            }
            skills(word, "faCode") { entry(word, listOf(word + word)) }
            projects(word, "faLaptop") { project(word + word, organization, dates = "2020 – 2024") {} }
            education(word, "faGraduationCap") { entry("2020 – 2024") { +(word + word) } }
            references(word, "faQuoteLeft") {
                repeat(3) { referee(word, word, organization, "2020 – 2024", "$word@engineering.example.org") }
            }
        }
    }

    private fun browse(cv: Cv = ContractSamples.complete, test: Browser.() -> Unit) {
        val site = directory.resolve("site")
        WebRenderer.render(cv, site)
        cv.photo?.let { site.resolve("favicon.png").copyTo(site.resolve(it.file), overwrite = true) }
        Browser.open(site).use(test)
    }

    private fun Browser.shown() = visible(".portfolio-section").map { it.getDomAttribute("id") }

    private fun Browser.assertShows(section: String) = assertEquals(listOf(section), shown())

    private fun Browser.waitUntilShown(section: String) = waitUntil("section $section") { shown() == listOf(section) }

    private fun Browser.scrolled() =
        script("return Math.round(document.querySelector('.section-display').scrollTop)") as Long

    /** The position after the key has scrolled the section. Chrome scrolls smoothly, so this takes a moment. */
    private fun Browser.scrollWith(key: Keys): Long {
        script(
            """
            window.scrollEnded = false;
            document.querySelector('.section-display')
              .addEventListener('scrollend', () => { window.scrollEnded = true; }, { once: true });
            """.trimIndent(),
        )
        press(key)
        waitUntil("end of scrolling") { script("return window.scrollEnded") == true }
        return scrolled()
    }

    /** Whether the element has accepted the focus. */
    private fun Browser.focus(selector: String) = script(
        "const e = document.querySelector(\"$selector\"); e.focus(); return document.activeElement === e",
    )

    private companion object {
        const val PARAGRAPHS = 12
        const val BOLD = 700
    }
}
