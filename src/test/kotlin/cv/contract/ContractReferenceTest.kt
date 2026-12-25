package cv.contract

import java.nio.file.Path
import kotlin.io.path.createParentDirectories
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

/** Keeps `docs/contract.md` equal to the contract in the code. */
class ContractReferenceTest {
    @Test
    fun `the reference documentation matches the contract`() {
        val expected = reference()
        val generated = Path.of("build/contract.md").createParentDirectories()
        generated.writeText(expected)

        val documentation = Path.of("docs/contract.md")
        assertEquals(
            expected,
            documentation.readText(),
            "$documentation is outdated. Replace it with $generated, which was just generated from the contract.",
        )
    }

    private fun reference(): String = buildString {
        appendLine("<!-- Generated from cv.contract by ContractReferenceTest. Do not edit. -->")
        appendLine()
        appendLine(INTRODUCTION.format(CvContract.VERSION))
        appendLine()
        appendLine("## Kinds of values")
        appendLine()
        table("Kind", "What a template gets")
        kinds().forEach { row(it.name, it.description) }
        appendLine()
        appendLine(PAGE_BREAKS)
        appendLine()
        appendLine("## Document, contacts and sections")
        listOf(DocumentType, ContactType, SectionType).forEach { type(it) }
        appendLine()
        appendLine("## Section types")
        appendLine()
        table("`type`", "Objects", "Content")
        CvContract.sectionKinds.forEach { row("`${it.typeName}`", "`${it.objectType}`", it.description) }
        appendLine()
        appendLine("## Object types")
        CvContract.objectTypes.forEach { type(it) }
        appendLine()
        appendLine(ADDITIONS)
        type(DetailType)
    }

    /** All kinds, in the order in which the contract uses them. */
    private fun kinds(): List<FieldKind<*>> =
        (listOf(DocumentType, ContactType, SectionType) + CvContract.objectTypes + DetailType)
            .flatMap { type -> type.fields.map { it.kind } }
            .distinct()

    private fun StringBuilder.type(type: ObjectType) {
        appendLine()
        appendLine("### `$type`")
        appendLine()
        appendLine(type.typeDescription)
        appendLine()
        table("Field", "Kind", "Required", "Meaning")
        type.fields.forEach { row("`$it`", it.kind.name, if (it.isRequired) "yes" else "", it.description) }
    }

    private fun StringBuilder.table(vararg titles: String) {
        row(*titles)
        row(*Array(titles.size) { "---" })
    }

    private fun StringBuilder.row(vararg cells: String) {
        appendLine(cells.joinToString(separator = " | ", prefix = "| ", postfix = " |"))
    }

    private companion object {
        val INTRODUCTION = """
            # Template contract

            Version %d.

            A CV consists of objects with named fields. The DSL creates the objects, and
            every output format gets the same types and names. A template decides how an
            object looks and where it goes.

            - The contract contains data only. Order, position, colors and separators belong
              to the template.
            - Only required fields are always there. A template must expect that any other
              field is missing. An empty value counts as missing.
            - Adding an optional field or a type does not change the version. A template must
              ignore fields that it does not know. Without a layout for a new type, it still
              works for every CV that does not use the type. For other CVs, the build fails
              and names the type. Removing or renaming a field or a type, or making a field
              required, needs a new version.

            [HTML templates](architecture.md#html-templates) describes how a web template uses
            the names. For LaTeX templates, the header of
            [`cvdsl-base.sty`](../src/main/resources/cv/render/latex/template/cvdsl-base.sty)
            lists the commands.
        """.trimIndent()

        val PAGE_BREAKS = """
            ## Page breaks

            A CV can choose places where the PDF can continue on the next page: between the
            parts of a value of the kind `blocks`, between the items of a bullet list, and
            between the objects of a `skills` section. A LaTeX template gets them as
            `\cvdslAllowPageBreak` inside the value or between the objects. It puts everything
            that should not split anywhere else into `\cvdslKeepTogether{…}`. The build fails if
            the end of an object is cut off, so a layout needs a `\cvdslMark` there. HTML
            templates get nothing, because a web page has no pages.
        """.trimIndent()

        val ADDITIONS = """
            ## What a CV adds

            A CV can add fields to every type except `summary`, and it can define its own
            types, see [Your own sections and fields](../README.md#your-own-sections-and-fields).

            - An added field has the name that the CV gives it, for example `teamSize`, next
              to the fields above. It is a text, or a rich text if any entry of the CV uses a
              style in it. Like an optional field, it can be missing.
            - `details` contains all added fields of an object with their labels. So a
              template can show them without knowing their names.
            - An object of a type that the CV defines has all fields of `item` and the added
              ones. If a template has no layout for the type, it shows the object with the
              layout for `item`. The section has the same type as its objects.
            - An added name starts with a lowercase letter and contains only letters and
              digits. An object cannot have two fields with the same name, but a field can have
              the name of a field of another type: a talk can have a `role`. The name of a type
              cannot be one of a type or a section type above, also not in another case.
              `document`, `section`, `sections`, `contact`, `contacts`, `objects`, `detail` and
              `details` have a meaning in templates, so they are not available. Neither is
              `default` for a type.
            - If a new version of cv-dsl adds a field or a type with the same name, the build
              fails and names it.
        """.trimIndent()
    }
}
