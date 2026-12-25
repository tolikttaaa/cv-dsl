package cv.contract.check

import cv.contract.CvContract
import cv.contract.ObjectLayouts
import cv.contract.ObjectType
import cv.model.Cv

/**
 * Checks that a template can show every CV that the contract allows. The
 * built-in templates must pass. Other templates can lack a type, for example one
 * that is newer than the template: they fail only for a CV that uses it.
 */
internal object ContractCheck {
    /**
     * Returns the problems of [template], or an empty list.
     *
     * @param layouts Object types that the template has a layout for.
     * @param render Renders a CV with the template and fails if that is not possible.
     */
    fun problems(template: String, layouts: Set<ObjectType>, render: (Cv) -> Unit): List<String> {
        val missing = CvContract.objectTypes - layouts
        // Each of them would fail again in the samples.
        if (missing.isNotEmpty()) return missing.map { ObjectLayouts.missingLayout(template, it) }
        return ContractSamples.all.mapNotNull { (name, sample) ->
            runCatching { render(sample) }.exceptionOrNull()?.let {
                "Template \"$template\" cannot show the $name sample CV: ${it.message}"
            }
        }
    }
}
