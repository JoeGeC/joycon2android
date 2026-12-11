package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.androidkeys.RoutedOutputs
import com.joegec.joycon2android.model.AppUiState

/** A player in mouse mode drives Android, so their pad and DSU rest: docs/virtual-gamepad.md#mouse-on-and-off */
class PadRest(private val modes: MouseModes) {

    fun route(state: AppUiState, routed: RoutedOutputs): RoutedOutputs {
        val resting = state.players.filter(modes::takesThePad).mapTo(mutableSetOf()) { it.player }
        if (resting.isEmpty()) return routed
        return routed.copy(
            gamepad = routed.gamepad.map { if (it.state.player in resting) it.copy(state = it.state.atRest()) else it },
            dsu = routed.dsu.map { if (it.player in resting) it.atRest() else it },
        )
    }
}
