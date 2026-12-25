package cv.contract

import cv.model.CustomField
import cv.model.RichText

/**
 * An object that follows the contract: a value for each required field and for
 * some of the optional ones.
 *
 * @property type Type of the object, which decides about its fields.
 */
class ContractObject private constructor(val type: ObjectType, private val values: Map<Field<*>, Any>) {
    /** The value of a required field. */
    operator fun <V : Any> get(field: RequiredField<V>): V = checkNotNull(find(field)) { "$type.$field is missing" }

    /** The value of an optional field, or `null` if it is missing. */
    operator fun <V : Any> get(field: OptionalField<V>): V? = find(field)

    /** The fields that have a value. */
    val presentFields: Set<Field<*>> get() = values.keys

    /** The names and values of all present fields in the order of the contract, written in [format]. */
    internal fun write(format: ValueFormat): List<Pair<String, String>> =
        type.fields.mapNotNull { field -> write(field, format)?.let { field.name to it } }

    /** The value of [field] written in [format], or `null` if it is missing. */
    internal fun <V : Any> write(field: Field<V>, format: ValueFormat): String? =
        find(field)?.let { field.kind.write(it, format) }

    /** The items of [field] written in [format]. A single value is one item, and a missing one is none. */
    internal fun <V : Any> writeItems(field: Field<V>, format: ValueFormat): List<WrittenItem> =
        find(field)?.let { field.kind.writeItems(it, format) }.orEmpty()

    @Suppress("UNCHECKED_CAST") // Values.set accepts only values of the type of the field.
    private fun <V : Any> find(field: Field<V>): V? {
        require(field in type.fields) { "\"$type\" does not have this field \"$field\"" }
        return values[field] as V?
    }

    /** Collects the values of one object of [type]. Empty values count as missing. */
    internal class Values(private val type: ObjectType, private val place: String) {
        internal val present = mutableMapOf<Field<*>, Any>()

        operator fun <V : Any> set(field: Field<V>, value: V?) {
            val normalized = value?.let(field.kind::normalize)
            if (normalized == null || field.kind.isEmpty(normalized)) present -= field else present[field] = normalized
        }

        /** Sets the [custom] fields by name. Those that the CV adds are also listed in [details]. */
        fun set(custom: List<CustomField>, details: Field<List<ContractObject>>) {
            custom.forEach { set(type.field(it.name), it.value) }
            this[details] = custom
                .filter { type.field(it.name).let { field -> field in present && field !in type.base.fields } }
                .map { field ->
                    of(DetailType, "$place, field \"${field.name}\"") {
                        it[DetailType.name] = field.name
                        it[DetailType.label] = field.label
                        it[DetailType.value] = field.value
                    }
                }
        }

        private fun <V : Any> set(field: Field<V>, text: RichText) {
            this[field] = requireNotNull(field.kind.of(text)) {
                "$place: the field \"$field\" is plain text, so it cannot have styles or links"
            }
        }
    }

    internal companion object {
        /**
         * Creates an object of [type]. Fails if a required field has no value;
         * the message starts with [place], for example `Section "talks", entry 2`.
         */
        fun of(type: ObjectType, place: String, fill: (Values) -> Unit): ContractObject {
            val values = Values(type, place).also(fill).present
            val foreign = values.keys - type.fields.toSet()
            require(foreign.isEmpty()) { "\"$type\" has no field \"${foreign.first()}\"" }
            type.fields.find { it.isRequired && it !in values }?.let { missing ->
                throw IllegalArgumentException("$place: \"$type\" needs the field \"$missing\", but it is empty")
            }
            return ContractObject(type, values)
        }
    }
}
