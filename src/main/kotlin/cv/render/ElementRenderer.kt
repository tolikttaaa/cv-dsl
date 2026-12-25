package cv.render

/**
 * Renders one model [E] to a source fragment using format-specific context [C].
 * Complete format implementations expose these renderers through
 * [RendererBundle], which guarantees that an implementation is registered for
 * every type.
 */
fun interface ElementRenderer<E, C> {
    /** Renders [element] without mutating it or [context]. */
    fun render(element: E, context: C): String
}
