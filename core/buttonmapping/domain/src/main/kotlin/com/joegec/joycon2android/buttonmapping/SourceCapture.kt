package com.joegec.joycon2android.buttonmapping

/**
 * Collects every source a player holds until they let go of them all. What was held [before] it
 * started counts only once pressed again.
 */
data class SourceCapture(
    private val before: Set<MappingSource>,
    val collected: Set<MappingSource> = emptySet(),
    val released: Boolean = false,
) {
    fun next(held: Set<MappingSource>): SourceCapture {
        val stillBefore = before intersect held
        val pressed = held - stillBefore
        return SourceCapture(
            before = stillBefore,
            collected = collected + pressed.filterNot(::onCollectedStick),
            released = collected.isNotEmpty() && pressed.isEmpty(),
        )
    }

    // A stick rolls through its neighbours on the way out and back, so its first direction stands.
    private fun onCollectedStick(source: MappingSource) =
        source is MappingSource.Stick && collected.any { it is MappingSource.Stick && it.stick == source.stick }
}
