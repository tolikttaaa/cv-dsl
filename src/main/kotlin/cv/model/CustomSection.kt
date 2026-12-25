package cv.model

/**
 * One field that a CV defines itself, in addition to those of cv-dsl.
 *
 * @property name Name that templates use, for example `teamSize`.
 * @property value The text to show.
 * @property label What the field is called in the output, for example `Team size`.
 *   The default is made of the [name].
 */
data class CustomField(val name: String, val value: RichText, val label: String = labelOf(name)) {
    private companion object {
        private val wordStart = Regex("(?<=[a-z0-9])(?=[A-Z])")

        /** `teamSize` → `Team size`, `credentialID` → `Credential ID`. */
        fun labelOf(name: String): String = name.split(wordStart)
            .joinToString(" ") { word -> if (word.drop(1).any(Char::isLowerCase)) word.lowercase() else word }
            .replaceFirstChar(Char::uppercaseChar)
    }
}

/**
 * One entry of a [CustomSection].
 *
 * @property fields All fields that have a text, in the order of the DSL. `title`,
 *   `subtitle`, `dates` and `url` have a usual place in every output. All others
 *   are shown with their label.
 * @property description Body text.
 * @property tags Keywords.
 */
data class CustomItem(
    val fields: List<CustomField>,
    val description: Description = Description(emptyList()),
    val tags: List<String> = emptyList(),
    /** Render targets this entry appears in. */
    val scope: RenderScope = RenderScope.all,
    /** Where this entry must land in the PDF. */
    val pageFit: PageFit = PageFit.Anywhere,
)

/**
 * A section with a type of entries that the CV defines itself, for example
 * certifications, talks or awards.
 *
 * @property type Name of one entry, for example `talk`. A template can have a
 *   layout for it; otherwise its entries get the general layout.
 */
data class CustomSection(
    override val id: String,
    override val title: String,
    override val webTitle: String,
    override val icon: String,
    val type: String,
    val items: List<CustomItem>,
    /** Render targets this section appears in. */
    override val scope: RenderScope = RenderScope.all,
    override val pageFit: PageFit = PageFit.Anywhere,
) : Section
