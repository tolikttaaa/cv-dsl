package cv.contract

/**
 * The agreement about the data of a CV that the DSL and all templates share:
 * which objects exist and which fields they have.
 *
 * It contains data only. Order, position, colors and separators belong to the
 * template. `docs/contract.md` is generated from it.
 */
object CvContract {
    /**
     * Version of the contract. Adding an optional field or a type keeps the
     * version: an existing template still shows every CV that does not use the
     * new type. Removing or renaming one, or making a field required, raises it.
     */
    const val VERSION: Int = 1

    /** The types of a section, in the order of the documentation. */
    val sectionKinds: List<SectionKind> = SectionKind.entries

    /** The types of the objects inside sections. A complete template has a layout for each of them. */
    val objectTypes: List<ObjectType> = sectionKinds.map { it.objectType }.distinct()
}

/**
 * A type of section and the only type of object it contains.
 *
 * @property typeName Value of [SectionType.type].
 * @property objectType Type of its objects.
 * @property description What the section is for.
 */
enum class SectionKind(val typeName: String, val objectType: ObjectType, val description: String) {
    SUMMARY("summary", SummaryType, "The introduction. It has one object, or none without a text."),
    WORKS("works", WorkType, "Positions: work experience, teaching and so on."),
    SKILLS("skills", SkillType, "Skills by category."),
    PROJECTS("projects", ProjectType, "Projects."),
    EDUCATION("education", EducationType, "Education milestones."),
    REFERENCES("references", RefereeType, "Professional references."),
}
