package cv.contract

import cv.model.EducationEntry
import cv.model.Project
import cv.model.Referee
import cv.model.RenderTarget
import cv.model.SkillEntry
import cv.model.Work

// One function per entry type of the model. The place is used in error messages.

internal fun Work.toObject(place: String) = ContractObject.of(WorkType, place) {
    it[WorkType.role] = role
    it[WorkType.company] = company
    it[WorkType.location] = location
    it[WorkType.dates] = dates
    it[WorkType.description] = description
    it[WorkType.tags] = tags
}

internal fun SkillEntry.toObject(place: String) = ContractObject.of(SkillType, place) {
    it[SkillType.category] = category
    it[SkillType.skills] = skills
}

internal fun Project.toObject(place: String) = ContractObject.of(ProjectType, place) {
    it[ProjectType.name] = name
    it[ProjectType.company] = company
    it[ProjectType.dates] = dates
    it[ProjectType.description] = description
    it[ProjectType.tags] = tags
}

internal fun EducationEntry.toObject(place: String) = ContractObject.of(EducationType, place) {
    it[EducationType.dates] = years
    it[EducationType.degree] = degree
    it[EducationType.institution] = institution
    it[EducationType.location] = location
}

internal fun Referee.toObject(place: String, target: RenderTarget) = ContractObject.of(RefereeType, place) {
    it[RefereeType.name] = name
    it[RefereeType.role] = role
    it[RefereeType.company] = company
    it[RefereeType.dates] = period
    it[RefereeType.contacts] = contacts.toContacts(target, place)
}
