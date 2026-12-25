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
    }

    /** All kinds, in the order in which the contract uses them. */
    private fun kinds(): List<FieldKind<*>> =
        (listOf(DocumentType, ContactType, SectionType) + CvContract.objectTypes)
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

            Markdown and LaTeX work this way. HTML follows, see
            [#27](https://github.com/tolikttaaa/cv-dsl/issues/27). The header of
            [`cvdsl-base.sty`](../src/main/resources/cv/render/latex/template/cvdsl-base.sty)
            describes the commands that a LaTeX template uses.
        """.trimIndent()
    }
}
