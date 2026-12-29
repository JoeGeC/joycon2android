package com.joegec.joycon2android.frames

import com.joegec.joycon2android.androidkeys.RoutedOutputs
import com.joegec.joycon2android.gamepad.GamepadFrame
import com.joegec.joycon2android.model.AppUiState
import com.joegec.joycon2android.model.PlayerState

/** Each session frame: held chords are found, device keys take theirs, then the game's mapping shapes what's left for the pad and DSU. */
class SessionFrames(
    private val activePlayers: ActivePlayers,
    private val markUpright: (AppUiState) -> AppUiState,
    private val resolveChords: (AppUiState) -> AppUiState,
    private val routeDeviceKeys: (AppUiState) -> RoutedOutputs,
    private val forGame: (GamepadFrame) -> GamepadFrame,
    private val forDsu: (PlayerState) -> PlayerState,
    private val pushGamepad: (List<GamepadFrame>) -> Unit,
    private val pushDsu: (List<PlayerState>) -> Unit,
) {
    fun onState(state: AppUiState) {
        activePlayers.update(state)
        val routed = routeDeviceKeys(resolveChords(markUpright(state)))
        pushGamepad(routed.gamepad.map(forGame))
        pushDsu(routed.dsu.map(forDsu))
    }
}
