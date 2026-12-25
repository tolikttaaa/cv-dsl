package example

import cv.dsl.cv
import cv.dsl.fieldsOf
import cv.generation.CvApplication
import cv.model.CodeHost
import cv.model.Organization
import cv.model.PageFit
import cv.model.RenderScope
import cv.model.RenderTarget

private val simpleCv = cv {
    firstName = "Ada"
    lastName = "Lovelace"
    tagline = "Computing pioneer"
    footerText = "Ada Lovelace — CV"

    // PDF print settings: every font size scales with fontSize, and
    // generatePdf fails when the PDF outgrows maxPages.
    pdf {
        fontSize = 10.5
        maxPages = 1
    }

    social {
        row {
            email("ada@example.com")
            github("ada")
            // The address appears in the PDF only — scopes hide elements per render target.
            address("London, UK", scope = RenderScope.only(RenderTarget.PDF))
        }
    }

    summary("Summary", "faUser", webTitle = "About") {
        paragraph("I turn mathematical ideas into practical algorithms.") {
            highlight("algorithms", bold, colored(cv.model.CvColor.ACCENT))
        }
    }

    // Page rules are verified after compilation, like maxPages.
    experience("Experience", "faSuitcase", id = "experience", pageFit = PageFit.OnPage(1)) {
        work(
            role = "Mathematician",
            company = Organization("Analytical Engines", "https://en.wikipedia.org/wiki/Analytical_engine"),
            location = "London",
            dates = "1842 – 1843",
            tags = listOf("Algorithms", "Mathematics", "Research"),
            // Your own fields, shown as "Team size: 2".
            fields = fieldsOf("teamSize" to "2"),
        ) {
            paragraph("Translated and expanded the first published description of the Analytical Engine.") {
                bold("expanded")
            }
            bullets {
                item("Published the first algorithm designed for a machine.") { bold("first algorithm") }
                item("Explained how machines could manipulate symbols beyond arithmetic.")
            }
        }
    }

    projects("Projects", "faLaptop") {
        project(
            name = "Notes on the Analytical Engine",
            // Rendered as "analytical-engine-notes | GitHub <GitHub icon>", linked to the repository.
            company = Organization.repository(CodeHost.GITHUB, "ada", "analytical-engine-notes"),
            dates = "1843",
            tags = listOf("Algorithms", "Technical writing"),
        ) {
            paragraph("Annotated translation that contains the first published algorithm.")
        }
    }

    skills("Skills", "faCode") {
        entry("Technical", listOf("Algorithms", "Mathematics", "Technical writing"))
        entry("Collaboration", listOf("Research", "Peer review"))
    }

    education("Education", "faGraduationCap") {
        entry(
            years = "1828 – 1835",
            degree = "Private study in advanced mathematics",
            institution = Organization("University of London", "https://www.london.ac.uk"),
            location = "London",
        )
    }

    // A section with your own type of entries. Every output shows the title, subtitle, dates and
    // url at their usual place, and other fields with a label, here "Credential ID: AE-1843".
    objects("Certifications", "faCertificate", id = "certifications", type = "certification") {
        item {
            field("title", "Certified Engine Programmer")
            field("subtitle", "Analytical Engines")
            field("dates", "1843")
            field("url", "https://en.wikipedia.org/wiki/Analytical_engine")
            field("credentialID", "AE-1843")
        }
    }
}

fun main(args: Array<String>) = CvApplication(simpleCv).run(args)
