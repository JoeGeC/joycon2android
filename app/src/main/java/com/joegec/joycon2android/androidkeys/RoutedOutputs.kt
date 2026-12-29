package com.joegec.joycon2android.androidkeys

import com.joegec.joycon2android.gamepad.GamepadFrame
import com.joegec.joycon2android.gamepad.keyboard.KeyboardFrame
import com.joegec.joycon2android.model.MouseAction
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState

data class RoutedOutputs(
    val gamepad: List<GamepadFrame>,
    val dsu: List<PlayerState>,
    val keyboard: KeyboardFrame = KeyboardFrame(),
    val mouseActions: Set<MouseAction> = emptySet(),
) {
    fun withPadsAtRest(players: Set<PlayerNumber>): RoutedOutputs = copy(
        gamepad = gamepad.map { if (it.state.player in players) it.copy(state = it.state.atRest()) else it },
        dsu = dsu.map { if (it.player in players) it.atRest() else it },
    )
}
