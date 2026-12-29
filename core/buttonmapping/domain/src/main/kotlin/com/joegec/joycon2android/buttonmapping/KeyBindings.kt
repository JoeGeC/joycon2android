package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.PlayerState

/**
 * Keys the app presses itself. Buttons as the controller reports them and stick directions in the
 * hardware's own axes, both before any sideways rotation.
 */
data class KeyBindings<K>(val sources: Map<K, List<MappingSource>> = emptyMap()) {

    private val boundButtonIds: Set<String> =
        sources.values.flatten().filterIsInstance<MappingSource.Button>().mapTo(mutableSetOf()) { it.button.id }
    private val boundTilts: List<MappingSource.Stick> =
        sources.values.flatten().filterIsInstance<MappingSource.Stick>().distinct()
    private val boundChordIds: Set<String> =
        sources.values.flatten().filterIsInstance<MappingSource.Chord>().mapTo(mutableSetOf()) { it.id }

    /** [wasHeld] lets a held stick key ride a little below the tilt that pressed it, so it never chatters. */
    fun heldKeys(state: PlayerState, wasHeld: Set<K> = emptySet()): Set<K> =
        sources.filter { (key, bound) -> bound.any { it.heldBy(state, key in wasHeld) } }.keys

    /** A source both bind holds each one's key; one bound to the same key twice still holds it once. */
    operator fun plus(other: KeyBindings<K>): KeyBindings<K> =
        KeyBindings((sources.keys + other.sources.keys).associateWith { key ->
            (sources[key].orEmpty() + other.sources[key].orEmpty()).distinct()
        })

    fun without(key: K): KeyBindings<K> = if (key in sources) KeyBindings(sources - key) else this

    fun withoutStick(stick: StickSource): KeyBindings<K> = KeyBindings(
        sources.mapValues { (_, bound) -> bound.filterNot { it is MappingSource.Stick && it.stick == stick } }
            .filterValues { it.isNotEmpty() },
    )

    fun withheldFrom(state: PlayerState): PlayerState {
        if (boundButtonIds.isEmpty() && boundTilts.isEmpty() && boundChordIds.isEmpty()) return state
        val buttonsWithheld = state.withoutPressed(boundButtonIds).copy(heldChords = state.heldChords - boundChordIds)
        return boundTilts.fold(buttonsWithheld) { acc, tilt -> acc.withoutTilt(tilt.stick, tilt.direction) }
    }
}
