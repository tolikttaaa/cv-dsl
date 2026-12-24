package example

import cv.dsl.cv
import cv.generation.CvApplication
import cv.model.Organization

private val myCv = cv {
    firstName = "Ada"
    lastName = "Lovelace"
    tagline = "Computing pioneer"
    footerText = "Ada Lovelace — CV"

    social {
        row {
            email("ada@example.com")
            github("ada")
        }
    }

    summary("Summary", "faUser") {
        paragraph("I turn mathematical ideas into practical algorithms.") {
            bold("algorithms")
        }
    }

    experience("Experience", "faSuitcase", id = "experience") {
        work(
            role = "Mathematician",
            company = Organization("Analytical Engines"),
            location = "London",
            dates = "1842 – 1843",
            tags = listOf("Algorithms", "Mathematics"),
        ) {
            paragraph("Wrote and published the first algorithm for a machine.")
        }
    }
}

fun main(args: Array<String>) = CvApplication(myCv).run(args)
