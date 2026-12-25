package cv.contract

import cv.model.CustomItem
import cv.model.EducationEntry
import cv.model.Project
import cv.model.Referee
import cv.model.RenderTarget
import cv.model.SkillEntry
import cv.model.Work

// One function per entry type of the model. The place is used in error messages.

internal fun Work.toObject(place: String, types: CvTypes = CvTypes.contract) =
    ContractObject.of(types.of(WorkType), place) {
        it[WorkType.role] = role
        it[WorkType.company] = company
        it[WorkType.location] = location
        it[WorkType.dates] = dates
        it[WorkType.description] = description
        it[WorkType.tags] = tags
        it.set(fields, WorkType.details)
    }

internal fun SkillEntry.toObject(place: String, types: CvTypes = CvTypes.contract) =
    ContractObject.of(types.of(SkillType), place) {
        it[SkillType.category] = category
        it[SkillType.skills] = skills
        it.set(fields, SkillType.details)
    }

internal fun Project.toObject(place: String, types: CvTypes = CvTypes.contract) =
    ContractObject.of(types.of(ProjectType), place) {
        it[ProjectType.name] = name
        it[ProjectType.company] = company
        it[ProjectType.dates] = dates
        it[ProjectType.description] = description
        it[ProjectType.tags] = tags
        it.set(fields, ProjectType.details)
    }

internal fun EducationEntry.toObject(place: String, types: CvTypes = CvTypes.contract) =
    ContractObject.of(types.of(EducationType), place) {
        it[EducationType.dates] = years
        it[EducationType.degree] = degree
        it[EducationType.institution] = institution
        it[EducationType.location] = location
        it.set(fields, EducationType.details)
    }

internal fun Referee.toObject(place: String, types: CvTypes, target: RenderTarget) =
    ContractObject.of(types.of(RefereeType), place) {
        it[RefereeType.name] = name
        it[RefereeType.role] = role
        it[RefereeType.company] = company
        it[RefereeType.dates] = period
        it[RefereeType.contacts] = contacts.toContacts(target, place)
        it.set(fields, RefereeType.details)
    }

internal fun CustomItem.toObject(place: String, type: ObjectType) = ContractObject.of(type, place) {
    it[ItemType.description] = description
    it[ItemType.tags] = tags
    it.set(fields, ItemType.details)
}
