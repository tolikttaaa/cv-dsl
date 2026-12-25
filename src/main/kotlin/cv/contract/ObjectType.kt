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
    open val fields: List<Field<*>> get() = declared.toList()

    /** The type of the [CvContract] that this one extends with fields of a CV, or this type itself. */
    open val base: ObjectType get() = this

    /** Whether a CV defines this type itself. A template can show its objects with the layout of the [base]. */
    internal val isOwn: Boolean get() = typeName != base.typeName

    /** Returns the field called [name], or fails with a list of the fields that exist. */
    fun field(name: String): Field<*> = requireNotNull(fields.find { it.name == name }) {
        "\"$typeName\" has no field \"$name\". Its fields are: ${fields.joinToString()}"
    }

    override fun toString(): String = typeName

    internal fun <V : Any> required(name: String, kind: FieldKind<V>, description: String): RequiredField<V> =
        RequiredField(name, kind, description).also(declared::add)

    internal fun <V : Any> optional(name: String, kind: FieldKind<V>, description: String): OptionalField<V> =
        OptionalField(name, kind, description).also(declared::add)
}

/**
 * A type of one CV: a type of the contract with the fields that the CV adds, or a
 * type that the CV defines itself, which is an [ItemType] with more fields.
 *
 * @property base Type of the contract. All its fields are part of this type.
 * @param added Fields that the [base] does not have.
 */
internal class ExtendedType(name: String, override val base: ObjectType, added: List<Field<*>>) :
    ObjectType(name, base.typeDescription) {
    override val fields: List<Field<*>> = base.fields + added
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
    val type = required(
        "type",
        FieldKind.Text,
        "One of the section types below, or the type of the objects if the CV defines it.",
    )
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
    val details = optional("details", FieldKind.DetailList, "Fields that the CV adds.")
}

/** One row of the skills table. */
object SkillType : ObjectType("skill", "A category of skills.") {
    val category = required("category", FieldKind.Text, "Name of the category.")
    val skills = required("skills", FieldKind.TextList, "The skills in it.")
    val details = optional("details", FieldKind.DetailList, "Fields that the CV adds.")
}

/** One project. */
object ProjectType : ObjectType("project", "One project.") {
    val name = required("name", FieldKind.Text, "Name of the project.")
    val company = optional("company", FieldKind.OrganizationName, "Organization or repository it belongs to.")
    val dates = optional("dates", FieldKind.Text, "Period, for example `2022`.")
    val description = optional("description", FieldKind.Blocks, "What the project is about.")
    val tags = optional("tags", FieldKind.TextList, "Keywords, for example technologies.")
    val details = optional("details", FieldKind.DetailList, "Fields that the CV adds.")
}

/** One education milestone. */
object EducationType : ObjectType("education", "One education milestone.") {
    val dates = required("dates", FieldKind.Text, "Period, for example `2018 – 2022`.")
    val degree = required(
        "degree",
        FieldKind.StyledText,
        "Degree or course. An entry that is written as free text has the whole text here and no institution or " +
            "location.",
    )
    val institution = optional("institution", FieldKind.OrganizationName, "School or university.")
    val location = optional("location", FieldKind.Text, "City or country of the institution.")
    val details = optional("details", FieldKind.DetailList, "Fields that the CV adds.")
}

/** One professional reference. */
object RefereeType : ObjectType("referee", "A person who can give a reference.") {
    val name = required("name", FieldKind.Text, "Name of the person.")
    val role = optional("role", FieldKind.Text, "Job title of the person.")
    val company = optional("company", FieldKind.OrganizationName, "Where you worked together.")
    val dates = optional("dates", FieldKind.Text, "When you worked together.")
    val contacts = optional("contacts", FieldKind.ContactList, "How to reach the person, never an `address`.")
    val details = optional("details", FieldKind.DetailList, "Fields that the CV adds.")
}

/** One entry of a type that a CV defines itself, for example a talk or a certification. */
object ItemType : ObjectType("item", "An entry of a type that the CV defines, for example a talk.") {
    val title = required("title", FieldKind.Text, "Name of the entry.")
    val subtitle = optional("subtitle", FieldKind.StyledText, "Second part of the heading, for example who issued it.")
    val dates = optional("dates", FieldKind.Text, "Date or period.")
    val url = optional("url", FieldKind.Url, "Where the title links to.")
    val description = optional("description", FieldKind.Blocks, "What the entry is about.")
    val tags = optional("tags", FieldKind.TextList, "Keywords.")
    val details = optional("details", FieldKind.DetailList, "Fields that the CV adds.")
}

/** One field that a CV adds. Besides, an object has this field under its [name]. */
object DetailType : ObjectType("detail", "A field that the CV adds to an object.") {
    val name = required("name", FieldKind.Text, "Name of the field, for example `teamSize`.")
    val label = required("label", FieldKind.Text, "What to call it, for example `Team size`.")
    val value = required("value", FieldKind.StyledText, "The text of the field.")
}
