package cv.contract.check

import cv.dsl.cv
import cv.dsl.fieldsOf
import cv.model.CodeHost
import cv.model.Cv
import cv.model.CvColor
import cv.model.Organization

/** CVs that together contain everything a template can receive. */
internal object ContractSamples {
    private val unnamed = Organization("")

    /** Every type of section, object and contact, with all fields, and a type of its own. */
    val complete: Cv = cv {
        firstName = "Ada"
        lastName = "Lovelace"
        tagline = "Mathematician & writer"
        footerText = "Sample CV"
        photo("photo.png")
        social {
            row {
                phone("+44 20 0000 0000")
                email("ada@example.com")
                address("London, UK")
            }
            row {
                telegram("ada")
                linkedin("ada-lovelace")
                leetcode("ada")
                github("ada")
            }
        }
        summary("Summary", "faUser", webTitle = "About") {
            paragraph("I turn algorithms into practical machines, 100% by hand.") {
                highlight("algorithms", linkTo("https://example.com/a_b?c=d#e"), bold)
                italic("practical")
                colored(CvColor.ACCENT, "machines")
                nowrap("by hand")
            }
            bullets {
                item("Published the first algorithm.")
                item("Described symbols {beyond} arithmetic.")
            }
        }
        experience("Experience", "faSuitcase", id = "experience") {
            work(
                role = "Mathematician",
                company = Organization("Analytical Engines", "https://example.com/engine"),
                location = "London",
                dates = "1842 – 1843",
                tags = listOf("Algorithms", "C, C++", "1 ... 4"),
                fields = fieldsOf("teamSize" to "2", "budget" to "100% {private}"),
            ) {
                paragraph("Translated an article.")
                allowPageBreak()
                bullets { item("Added notes to it.") }
            }
        }
        skills("Skills", "faCode") {
            entry("Technical", listOf("Algorithms", "Bernoulli numbers"), fields = fieldsOf("level" to "Expert"))
        }
        projects("Projects", "faLaptop") {
            project(
                name = "Note G",
                company = Organization.repository(CodeHost.GITHUB, "ada", "engine"),
                dates = "1843",
                tags = listOf("Research", "Sums, series"),
                fields = fieldsOf { field("pageCount", "66", label = "Pages") },
            ) { paragraph("A method for Bernoulli numbers.") }
        }
        education("Education", "faGraduationCap") {
            entry(
                years = "1828 – 1835",
                degree = "Private study",
                institution = Organization("University of London", "https://example.com/university"),
                location = "London",
                fields = fieldsOf("tutor" to "Augustus De Morgan"),
            )
        }
        references("References", "faQuoteLeft") {
            referee(
                name = "Charles Babbage",
                role = "Inventor",
                company = Organization("Analytical Engines", "https://example.com/engine"),
                period = "1833 – 1852",
                fields = fieldsOf("relation" to "Co-author"),
            ) {
                email("charles@example.com")
                phone("+44 20 0000 0001")
                telegram("charles_babbage")
                linkedin("charles-babbage")
                leetcode("charles")
                github("charles")
            }
        }
        objects("Talks", "faMicrophone", id = "talks", type = "talk") {
            item {
                field("title", "Notes on the Engine & more")
                field("subtitle") { link("https://example.com/society", "Royal Society") }
                field("dates", "June 1843")
                field("url", "https://example.com/talk_1#notes")
                field("room", "Main hall")
                field("audience") { bold("300"); +" people" }
                description {
                    paragraph("How a machine could write music.")
                    bullets { item("With a demonstration.") }
                }
                tags("Music", "Cards, punched")
            }
        }
    }

    /** Every type of section and object, with the required fields only. */
    val minimal: Cv = cv {
        firstName = "Ada"
        lastName = "Lovelace"
        social { row { address("London, UK") } }
        summary("Summary", "faUser") { paragraph("Mathematician.") }
        experience("Experience", "faSuitcase", id = "experience") {
            work("Mathematician", Organization("Analytical Engines"), location = "", dates = "1842") {}
        }
        skills("Skills", "faCode") { entry("Technical", listOf("Algorithms")) }
        projects("Projects", "faLaptop") { project("Note G", unnamed, dates = "") {} }
        education("Education", "faGraduationCap") { entry("1835") { +"Advanced mathematics" } }
        references("References", "faQuoteLeft") {
            referee("Charles Babbage", role = "", company = unnamed, period = "") {}
        }
        objects("Talks", "faMicrophone", id = "talks", type = "talk") { item { field("title", "First talk") } }
    }

    /** All samples by name. */
    val all: Map<String, Cv> = mapOf("complete" to complete, "minimal" to minimal)
}
