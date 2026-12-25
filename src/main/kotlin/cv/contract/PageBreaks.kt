package cv.contract

/**
 * Adapts places between the elements of a list to the elements that are left.
 * Each place is the number of elements before it. A place at the start or at the
 * end is not between two elements, so it is dropped.
 *
 * @param kept For every element of the original list, whether it is left.
 */
internal fun Set<Int>.between(kept: List<Boolean>): Set<Int> {
    val left = kept.count { it }
    return map { place -> kept.take(place).count { it } }.filter { it in 1 until left }.toSet()
}
