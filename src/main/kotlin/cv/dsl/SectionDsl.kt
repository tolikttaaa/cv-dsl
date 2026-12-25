package cv.dsl

import cv.model.CustomField
import cv.model.EducationEntry
import cv.model.Organization
import cv.model.PageFit
import cv.model.Project
import cv.model.Referee
import cv.model.RenderScope
import cv.model.SkillEntry
import cv.model.Work

/**
 * Builder for the positions of a works section (experience, teaching, …).
 */
@CvDsl
class WorksBuilder {
    internal val works = mutableListOf<Work>()

    /**
     * Adds one position.
     *
     * @param role Job title.
     * @param company Employer; the name is always rendered in bold and linked
     *   when [Organization.url] is set.
     * @param location City / country, shown next to the company. May be empty.
     * @param dates Human-readable period, e.g. `"May 2021 – January 2023"`.
     * @param tags Technology keywords shown as chips under the description. May be omitted.
     * @param scope Render targets the element appears in.
     * @param pageFit Where the position must land in the PDF.
     * @param fields Extra fields that your CV defines, see [fieldsOf].
     * @param description Body text: paragraphs and bullet lists.
     */
    fun work(
        role: String,
        company: Organization,
        location: String,
        dates: String,
        tags: List<String> = emptyList(),
        scope: RenderScope = RenderScope.all,
        pageFit: PageFit = PageFit.Anywhere,
        fields: List<CustomField> = emptyList(),
        description: DescriptionBuilder.() -> Unit,
    ) {
        works += Work(
            role = role,
            company = company,
            location = location,
            dates = dates,
            description = DescriptionBuilder().apply(description).build(),
            tags = tags,
            scope = scope,
            pageFit = pageFit,
            fields = fields,
        )
    }
}

/**
 * Builder for the rows of the skills table.
 */
@CvDsl
class SkillsBuilder {
    internal val entries = mutableListOf<SkillEntry>()
    internal val pageBreaks = mutableSetOf<Int>()

    /**
     * Adds a row: a [category] and the [skills] belonging to it.
     *
     * @param scope Render targets the element appears in.
     * @param pageFit Where the row must land in the PDF.
     * @param fields Extra fields that your CV defines, see [fieldsOf].
     */
    fun entry(
        category: String,
        skills: List<String>,
        scope: RenderScope = RenderScope.all,
        pageFit: PageFit = PageFit.Anywhere,
        fields: List<CustomField> = emptyList(),
    ) {
        entries += SkillEntry(category, skills, scope, pageFit, fields)
    }

    /**
     * Lets the PDF continue on the next page between the rows before and after
     * this call. Without it, all rows stay on one page. Other formats ignore the
     * call.
     */
    fun allowPageBreak() {
        pageBreaks += entries.size
    }
}

/**
 * Builder for the entries of a personal-projects section.
 */
@CvDsl
class ProjectsBuilder {
    internal val projects = mutableListOf<Project>()

    /**
     * Adds one project.
     *
     * @param name Project name.
     * @param company Organization the project was built at; the name is always
     *   rendered in bold and linked when [Organization.url] is set.
     * @param dates Human-readable period, e.g. `"2022"` or `"May 2021 – January 2023"`.
     * @param tags Technology keywords shown as chips under the description. May be omitted.
     * @param scope Render targets the element appears in.
     * @param pageFit Where the project must land in the PDF.
     * @param fields Extra fields that your CV defines, see [fieldsOf].
     * @param description Body text: paragraphs and bullet lists.
     */
    fun project(
        name: String,
        company: Organization,
        dates: String,
        tags: List<String> = emptyList(),
        scope: RenderScope = RenderScope.all,
        pageFit: PageFit = PageFit.Anywhere,
        fields: List<CustomField> = emptyList(),
        description: DescriptionBuilder.() -> Unit,
    ) {
        projects += Project(
            name = name,
            company = company,
            dates = dates,
            description = DescriptionBuilder().apply(description).build(),
            tags = tags,
            scope = scope,
            pageFit = pageFit,
            fields = fields,
        )
    }
}

/**
 * Builder for the milestones of an education section.
 */
@CvDsl
class EducationBuilder {
    internal val entries = mutableListOf<EducationEntry>()

    /**
     * Adds a milestone: a [years] label and a free-form rich-text [description].
     *
     * @param scope Render targets the element appears in.
     * @param pageFit Where the milestone must land in the PDF.
     * @param fields Extra fields that your CV defines, see [fieldsOf].
     */
    fun entry(
        years: String,
        scope: RenderScope = RenderScope.all,
        pageFit: PageFit = PageFit.Anywhere,
        fields: List<CustomField> = emptyList(),
        description: TextBuilder.() -> Unit,
    ) {
        entries += EducationEntry(years, richText(description), scope = scope, pageFit = pageFit, fields = fields)
    }

    /**
     * Adds a milestone assembled from structured fields, rendered as
     * `"<degree>: <institution>, <location>"`. The institution name is
     * emphasized in bold and linked when [Organization.url] is set.
     *
     * @param years Period label, e.g. `"2018 – 2022"`.
     * @param degree What was obtained, e.g. `"Bachelor’s Degree in Software Engineering"`.
     * @param institution School or university.
     * @param location City / country of the institution. May be empty.
     * @param scope Render targets the element appears in.
     * @param pageFit Where the milestone must land in the PDF.
     * @param fields Extra fields that your CV defines, see [fieldsOf].
     */
    fun entry(
        years: String,
        degree: String,
        institution: Organization,
        location: String,
        scope: RenderScope = RenderScope.all,
        pageFit: PageFit = PageFit.Anywhere,
        fields: List<CustomField> = emptyList(),
    ) {
        entries += EducationEntry(years, plainText(degree), institution, location, scope, pageFit, fields)
    }
}

/**
 * Builder for the entries of a references section.
 */
@CvDsl
class ReferencesBuilder {
    internal val referees = mutableListOf<Referee>()

    /**
     * Adds one professional reference with any number of contacts:
     *
     * ```kotlin
     * referee("Charles Babbage", "Inventor", Organization("Analytical Engines"), "1833 – 1852") {
     *     email("charles@example.com")
     *     phone("+44 20 0000 0000", scope = RenderScope.only(RenderTarget.PDF))
     * }
     * ```
     *
     * The [company] name is linked when [Organization.url] is set, but not
     * emphasized — the referee block stays compact.
     *
     * @param scope Render targets the element appears in.
     * @param pageFit Where the reference must land in the PDF.
     * @param fields Extra fields that your CV defines, see [fieldsOf].
     * @param contacts How to reach the person.
     */
    fun referee(
        name: String,
        role: String,
        company: Organization,
        period: String,
        scope: RenderScope = RenderScope.all,
        pageFit: PageFit = PageFit.Anywhere,
        fields: List<CustomField> = emptyList(),
        contacts: RefereeContactsBuilder.() -> Unit,
    ) {
        val entries = RefereeContactsBuilder().apply(contacts).entries.toList()
        referees += Referee(name, role, company, period, entries, scope, pageFit, fields)
    }

    /**
     * Adds one professional reference with an [email] address as the only
     * contact. It may be empty.
     *
     * @param scope Render targets the element appears in.
     * @param pageFit Where the reference must land in the PDF.
     * @param fields Extra fields that your CV defines, see [fieldsOf].
     */
    fun referee(
        name: String,
        role: String,
        company: Organization,
        period: String,
        email: String,
        scope: RenderScope = RenderScope.all,
        pageFit: PageFit = PageFit.Anywhere,
        fields: List<CustomField> = emptyList(),
    ) {
        referee(name, role, company, period, scope, pageFit, fields) {
            if (email.isNotBlank()) email(email)
        }
    }
}
