package cv.render.markdown

import cv.contract.ContactType
import cv.contract.ContractObject
import cv.contract.DetailType
import cv.contract.EducationType
import cv.contract.ItemType
import cv.contract.ObjectLayouts
import cv.contract.ProjectType
import cv.contract.RefereeType
import cv.contract.SkillType
import cv.contract.SummaryType
import cv.contract.WorkType
import cv.model.Description

/** How Markdown shows one object of each type of the contract. */
internal object MarkdownLayouts {
    val objects = ObjectLayouts(
        template = "markdown",
        layouts = mapOf(
            SummaryType to { MarkdownText.markdown(it[SummaryType.description]) },
            WorkType to ::work,
            ProjectType to ::project,
            SkillType to ::skill,
            EducationType to ::education,
            RefereeType to ::referee,
            ItemType to ::item,
        ),
    )

    private fun work(work: ContractObject): String = entry(
        title = work[WorkType.role],
        details = listOf(
            "**${MarkdownText.organization(work[WorkType.company])}**",
            work[WorkType.location]?.let(MarkdownText::escape),
            MarkdownText.escape(work[WorkType.dates]),
        ),
        description = work[WorkType.description],
        fields = work[WorkType.details],
        tags = work[WorkType.tags],
    )

    private fun project(project: ContractObject): String = entry(
        title = project[ProjectType.name],
        details = listOf(
            project[ProjectType.company]?.let { "**${MarkdownText.organization(it)}**" },
            project[ProjectType.dates]?.let(MarkdownText::escape),
        ),
        description = project[ProjectType.description],
        fields = project[ProjectType.details],
        tags = project[ProjectType.tags],
    )

    /** The general layout of a type that a CV defines itself. */
    private fun item(item: ContractObject): String = entry(
        title = item[ItemType.title],
        url = item[ItemType.url],
        details = listOf(
            item[ItemType.subtitle]?.let(MarkdownText::markdown),
            item[ItemType.dates]?.let(MarkdownText::escape),
        ),
        description = item[ItemType.description],
        fields = item[ItemType.details],
        tags = item[ItemType.tags],
    )

    @Suppress("LongParameterList") // One for each part of an entry.
    private fun entry(
        title: String,
        details: List<String?>,
        description: Description?,
        fields: List<ContractObject>?,
        tags: List<String>?,
        url: String? = null,
    ): String =
        listOf(
            heading(title, details, url),
            description?.let(MarkdownText::markdown),
            fields?.let(::details),
            tags?.joinToString(separator = " · ") { "`${it.replace("`", "")}`" },
        ).joinBlocks()

    private fun skill(skill: ContractObject): String {
        val skills = MarkdownText.escape(skill[SkillType.skills].joinToString())
        val value = listOf(skills, skill[SkillType.details]?.let(::details)).joinPresent(" · ")
        return "| ${MarkdownText.escape(skill[SkillType.category])} | $value |"
    }

    private fun education(education: ContractObject): String {
        val place = listOf(
            education[EducationType.institution]?.let { "**${MarkdownText.organization(it)}**" },
            education[EducationType.location]?.let(MarkdownText::escape),
        ).joinPresent(", ")
        val text = listOf(MarkdownText.markdown(education[EducationType.degree]), place).joinPresent(": ")
        val content = listOf(text, education[EducationType.details]?.let(::details)).joinPresent(" · ")
        return "- **${MarkdownText.escape(education[EducationType.dates])}** — $content"
    }

    private fun referee(referee: ContractObject): String {
        val details = listOf(
            referee[RefereeType.role]?.let(MarkdownText::escape),
            referee[RefereeType.company]?.let { "**${MarkdownText.organization(it)}**" },
            referee[RefereeType.dates]?.let(MarkdownText::escape),
        )
        return listOf(
            heading(referee[RefereeType.name], details + referee[RefereeType.details]?.let(::details)),
            referee[RefereeType.contacts]?.joinToString(" · ", transform = ::contact),
        ).joinLines()
    }

    /** Also used for the contacts of the header. */
    fun contact(contact: ContractObject): String =
        MarkdownText.link(MarkdownText.escape(contact[ContactType.text]), contact[ContactType.url])

    /** The fields that the CV adds, on one line. */
    private fun details(details: List<ContractObject>): String = details.joinToString(" · ") {
        "${MarkdownText.escape(it[DetailType.label])}: ${MarkdownText.markdown(it[DetailType.value])}"
    }

    private fun heading(title: String, details: List<String?>, url: String? = null): String =
        listOf("### ${MarkdownText.link(MarkdownText.escape(title), url)}", details.joinPresent(" · ")).joinLines()
}
