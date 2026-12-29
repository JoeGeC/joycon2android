package com.joegec.joycon2android.frames

import com.joegec.joycon2android.buttonmapping.MappingSource
import com.joegec.joycon2android.buttonmapping.heldBy
import com.joegec.joycon2android.buttonmapping.withoutTilt
import com.joegec.joycon2android.model.PlayerState

/** One player's chords from frame to frame: docs/virtual-gamepad.md#chords */
class ChordPresses(private val nowMs: () -> Long) {

    private var pressedAtMs = emptyMap<MappingSource, Long>()
    private var active = emptySet<MappingSource.Chord>()

    /** Fired a chord and not let go since, so they no longer act alone. */
    private var spent = emptySet<MappingSource>()
    private var waiting = emptySet<MappingSource.Button>()

    fun resolve(player: PlayerState, chords: List<MappingSource.Chord>): PlayerState {
        val now = nowMs()
        val held = chords.flatMapTo(mutableSetOf()) { it.parts }.filterTo(mutableSetOf()) { it.heldBy(player, it in pressedAtMs) }
        pressedAtMs = held.associateWith { pressedAtMs[it] ?: now }
        spent = spent intersect held
        active = longestHeld(chords, held).filterTo(mutableSetOf()) { it in active || it.parts.any { part -> part !in spent } }
        spent = spent + active.flatMap { it.parts }

        val tapped = waiting.filter { it !in held }
        waiting = (held - spent).filterIsInstance<MappingSource.Button>()
            .filterTo(mutableSetOf()) { now - pressedAtMs.getValue(it) < WAIT_MS }
        return player.without(spent + waiting)
            .withPressed(tapped.ids())
            .copy(heldChords = active.mapTo(mutableSetOf()) { it.id })
    }

    private fun longestHeld(chords: List<MappingSource.Chord>, held: Set<MappingSource>): List<MappingSource.Chord> {
        val whole = chords.filter { held.containsAll(it.parts) }
        return whole.filter { chord -> whole.none { it != chord && it.parts.containsAll(chord.parts) } }
    }

    private fun PlayerState.without(sources: Set<MappingSource>): PlayerState =
        sources.filterIsInstance<MappingSource.Stick>()
            .fold(withoutPressed(sources.filterIsInstance<MappingSource.Button>().ids())) { state, tilt ->
                state.withoutTilt(tilt.stick, tilt.direction)
            }

    private fun Collection<MappingSource.Button>.ids() = mapTo(mutableSetOf()) { it.button.id }

    private companion object {
        /** How long a chord's button waits for the rest before it acts alone. */
        const val WAIT_MS = 50L
    }
}
