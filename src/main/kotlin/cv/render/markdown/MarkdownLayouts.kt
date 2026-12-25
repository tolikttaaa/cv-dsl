package cv.render.markdown

import cv.contract.ContactType
import cv.contract.ContractObject
import cv.contract.EducationType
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
        tags = work[WorkType.tags],
    )

    private fun project(project: ContractObject): String = entry(
        title = project[ProjectType.name],
        details = listOf(
            project[ProjectType.company]?.let { "**${MarkdownText.organization(it)}**" },
            project[ProjectType.dates]?.let(MarkdownText::escape),
        ),
        description = project[ProjectType.description],
        tags = project[ProjectType.tags],
    )

    private fun entry(title: String, details: List<String?>, description: Description?, tags: List<String>?): String =
        listOf(
            heading(title, details),
            description?.let(MarkdownText::markdown),
            tags?.joinToString(separator = " · ") { "`${it.replace("`", "")}`" },
        ).joinBlocks()

    private fun skill(skill: ContractObject): String {
        val skills = MarkdownText.escape(skill[SkillType.skills].joinToString())
        return "| ${MarkdownText.escape(skill[SkillType.category])} | $skills |"
    }

    private fun education(education: ContractObject): String {
        val place = listOf(
            education[EducationType.institution]?.let { "**${MarkdownText.organization(it)}**" },
            education[EducationType.location]?.let(MarkdownText::escape),
        ).joinPresent(", ")
        val text = listOf(MarkdownText.markdown(education[EducationType.degree]), place).joinPresent(": ")
        return "- **${MarkdownText.escape(education[EducationType.dates])}** — $text"
    }

    private fun referee(referee: ContractObject): String {
        val details = listOf(
            referee[RefereeType.role]?.let(MarkdownText::escape),
            referee[RefereeType.company]?.let { "**${MarkdownText.organization(it)}**" },
            referee[RefereeType.dates]?.let(MarkdownText::escape),
        )
        return listOf(
            heading(referee[RefereeType.name], details),
            referee[RefereeType.contacts]?.joinToString(" · ", transform = ::contact),
        ).joinLines()
    }

    /** Also used for the contacts of the header. */
    fun contact(contact: ContractObject): String =
        MarkdownText.link(MarkdownText.escape(contact[ContactType.text]), contact[ContactType.url])

    private fun heading(title: String, details: List<String?>): String =
        listOf("### ${MarkdownText.escape(title)}", details.joinPresent(" · ")).joinLines()
}
