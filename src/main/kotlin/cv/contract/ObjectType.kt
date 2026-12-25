package cv.contract

/**
 * A type of object that templates receive, such as `work`, with its named fields.
 *
 * Subclasses declare each field once as a property. All Kotlin code refers to
 * the field through this property, so its name is not repeated anywhere.
 *
 * @property typeName Name in every output format.
 * @property typeDescription What an object of this type stands for.
 */
sealed class ObjectType(val typeName: String, val typeDescription: String) {
    private val declared = mutableListOf<Field<*>>()

    /** All fields, in the order of their declaration. */
    val fields: List<Field<*>> get() = declared.toList()

    /** Returns the field called [name], or fails with a list of the fields that exist. */
    fun field(name: String): Field<*> = requireNotNull(declared.find { it.name == name }) {
        "\"$typeName\" has no field \"$name\". Its fields are: ${declared.joinToString()}"
    }

    override fun toString(): String = typeName

    internal fun <V : Any> required(name: String, kind: FieldKind<V>, description: String): RequiredField<V> =
        RequiredField(name, kind, description).also(declared::add)

    internal fun <V : Any> optional(name: String, kind: FieldKind<V>, description: String): OptionalField<V> =
        OptionalField(name, kind, description).also(declared::add)
}

/** Header, footer and settings that belong to the whole CV. */
object DocumentType : ObjectType("document", "The CV itself.") {
    val firstName = required("firstName", FieldKind.Text, "Given name.")
    val lastName = required("lastName", FieldKind.Text, "Family name.")
    val tagline = optional("tagline", FieldKind.Text, "Short professional title.")
    val photo = optional("photo", FieldKind.File, "Profile photo.")
    val footer = optional("footer", FieldKind.Text, "Text for the page footer.")
    val language = required("language", FieldKind.Text, "Language code of the content, for example `en`.")
}

/** One way to contact somebody. */
object ContactType : ObjectType(
    "contact",
    "One way to contact the person of the CV or a referee, for example an e-mail address.",
) {
    val kind = required(
        "kind",
        FieldKind.Text,
        "What the entry is: `phone`, `telegram`, `email`, `linkedin`, `leetcode`, `github` or `address`. " +
            "More kinds can be added.",
    )
    val text = required("text", FieldKind.Text, "Text to show, for example `github.com/ada`.")
    val url = optional("url", FieldKind.Url, "Where the entry links to.")
}

/** What every section has, whatever it contains. */
object SectionType : ObjectType("section", "A titled part of the CV with objects of one type.") {
    val id = required("id", FieldKind.Text, "Unique name of the section in this CV, for example `experience`.")
    val type = required("type", FieldKind.Text, "One of the section types below.")
    val title = required("title", FieldKind.Text, "Heading. The PDF and the other formats can have different ones.")
    val icon = required("icon", FieldKind.Icon, "Icon that belongs to the heading.")
}

/** The introduction. */
object SummaryType : ObjectType("summary", "Introduction of the person.") {
    val description = required("description", FieldKind.Blocks, "The introduction.")
}

/** One position. */
object WorkType : ObjectType("work", "One position: employment, teaching and so on.") {
    val role = required("role", FieldKind.Text, "Job title.")
    val company = required("company", FieldKind.OrganizationName, "Employer.")
    val location = optional("location", FieldKind.Text, "City or country.")
    val dates = required("dates", FieldKind.Text, "Period, for example `May 2021 – January 2023`.")
    val description = optional("description", FieldKind.Blocks, "What the position was about.")
    val tags = optional("tags", FieldKind.TextList, "Keywords, for example technologies.")
}

/** One row of the skills table. */
object SkillType : ObjectType("skill", "A category of skills.") {
    val category = required("category", FieldKind.Text, "Name of the category.")
    val skills = required("skills", FieldKind.TextList, "The skills in it.")
}

/** One project. */
object ProjectType : ObjectType("project", "One project.") {
    val name = required("name", FieldKind.Text, "Name of the project.")
    val company = optional("company", FieldKind.OrganizationName, "Organization or repository it belongs to.")
    val dates = optional("dates", FieldKind.Text, "Period, for example `2022`.")
    val description = optional("description", FieldKind.Blocks, "What the project is about.")
    val tags = optional("tags", FieldKind.TextList, "Keywords, for example technologies.")
}

/** One education milestone. */
object EducationType : ObjectType("education", "One education milestone.") {
    val dates = required("dates", FieldKind.Text, "Period, for example `2018 – 2022`.")
    val degree = required(
        "degree",
        FieldKind.StyledText,
        "Degree or course. An entry that is written as free text has the whole text here and no other fields.",
    )
    val institution = optional("institution", FieldKind.OrganizationName, "School or university.")
    val location = optional("location", FieldKind.Text, "City or country of the institution.")
}

/** One professional reference. */
object RefereeType : ObjectType("referee", "A person who can give a reference.") {
    val name = required("name", FieldKind.Text, "Name of the person.")
    val role = optional("role", FieldKind.Text, "Job title of the person.")
    val company = optional("company", FieldKind.OrganizationName, "Where you worked together.")
    val dates = optional("dates", FieldKind.Text, "When you worked together.")
    val contacts = optional("contacts", FieldKind.ContactList, "How to reach the person, never an `address`.")
}
