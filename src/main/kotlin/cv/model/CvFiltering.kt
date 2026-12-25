package cv.model

/** Returns a CV filtered for [target]; elements are visible to every target by default. */
internal fun Cv.visibleTo(target: RenderTarget): Cv = copy(
    sections = sections
        .filter { it.scope.includes(target) }
        .map { section ->
            when (section) {
                is SummarySection -> section.copy()
                is WorksSection -> section.copy(works = section.works.filter { it.scope.includes(target) })
                is SkillsSection -> section.copy(entries = section.entries.filter { it.scope.includes(target) })
                is ProjectsSection -> section.copy(projects = section.projects.filter { it.scope.includes(target) })
                is EducationSection -> section.copy(entries = section.entries.filter { it.scope.includes(target) })
                is ReferencesSection -> section.copy(
                    referees = section.referees
                        .filter { it.scope.includes(target) }
                        .map { it.copy(contacts = it.contacts.visibleTo(target)) },
                )
                is CustomSection -> section.copy(items = section.items.filter { it.scope.includes(target) })
            }
        },
    social = social
        .map { it.visibleTo(target) }
        .filter { it.isNotEmpty() },
)

private fun <T : Social> List<T>.visibleTo(target: RenderTarget): List<T> = filter { it.scope.includes(target) }
