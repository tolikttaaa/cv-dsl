package cv.testing

import cv.dsl.CvBuilder
import cv.dsl.cv
import cv.model.Cv

/** A CV with a name, for tests that do not care about it. */
internal fun namedCv(block: CvBuilder.() -> Unit = {}): Cv = cv {
    firstName = "Ada"
    lastName = "Lovelace"
    block()
}
