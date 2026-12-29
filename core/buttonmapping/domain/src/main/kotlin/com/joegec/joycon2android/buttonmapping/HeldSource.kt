package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.PlayerState

internal const val PRESS_TILT = 0.5f
private const val RELEASE_TILT = 0.35f

/**
 * Whether [state] holds this source, given in the hardware's own axes. [wasHeld] lets a stick ride a
 * little below the tilt that pressed it, so it never chatters.
 */
fun MappingSource.heldBy(state: PlayerState, wasHeld: Boolean = false): Boolean = when (this) {
    is MappingSource.Button -> button.id in state.pressed
    is MappingSource.Stick -> state.tilt(stick, direction) >= if (wasHeld) RELEASE_TILT else PRESS_TILT
    is MappingSource.Chord -> id in state.heldChords
}
