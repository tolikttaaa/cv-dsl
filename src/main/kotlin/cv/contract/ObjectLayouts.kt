package cv.contract

/**
 * The layouts of a template that is written in Kotlin: for each object type,
 * how one object looks.
 *
 * @property template Name of the template for error messages.
 */
internal class ObjectLayouts(
    val template: String,
    private val layouts: Map<ObjectType, (ContractObject) -> String>,
) {
    /** The object types that have a layout. */
    val types: Set<ObjectType> get() = layouts.keys

    /** Writes [element] with the layout of its type. Fails without a layout, so that no part of a CV gets lost. */
    fun render(element: ContractObject): String {
        val layout = layouts[element.type] ?: error(missingLayout(template, element.type))
        return layout(element)
    }

    companion object {
        /** The message for a [template] that does not support [type]. */
        fun missingLayout(template: String, type: ObjectType) = "Template \"$template\" has no layout for \"$type\""
    }
}
