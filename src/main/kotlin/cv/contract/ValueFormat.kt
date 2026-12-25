package cv.contract

import cv.model.Description
import cv.model.Organization
import cv.model.RichText

/**
 * How one output format writes the values of the contract, with one function per
 * [FieldKind]. The results are safe to insert into a template as they are.
 */
internal interface ValueFormat {
    /** Escapes a plain text. */
    fun text(value: String): String

    /** Writes text with links and styles. */
    fun styledText(value: RichText): String

    /** Writes paragraphs and bullet lists. */
    fun blocks(value: Description): String

    /** Writes the name of an organization with its link and code host. */
    fun organization(value: Organization): String

    /** Writes several plain texts. */
    fun textList(value: List<String>): String

    /** Writes several objects of [type], a [ContactType] or a [DetailType]. */
    fun objects(type: ObjectType, value: List<ContractObject>): String

    /** Writes the address of a link. */
    fun url(value: String): String

    /** Writes the path of a file. */
    fun file(value: String): String

    /** Writes an icon name such as `faCode`. */
    fun icon(value: String): String
}
