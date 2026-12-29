package com.joegec.joycon2android.frames

import com.joegec.joycon2android.buttonmapping.PlayerChords
import com.joegec.joycon2android.model.AppUiState
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import kotlinx.coroutines.flow.StateFlow

/** Finds the chords each player holds, before anything reads their buttons: docs/virtual-gamepad.md#chords */
class ChordFrames(private val chords: StateFlow<Map<PlayerNumber, PlayerChords>>, private val nowMs: () -> Long) {

    private val presses = mutableMapOf<PlayerNumber, ChordPresses>()

    fun resolved(state: AppUiState): AppUiState {
        val bound = chords.value.filterValues { it.chords.isNotEmpty() }
        presses.keys.retainAll(bound.keys intersect state.players.mapTo(mutableSetOf()) { it.player })
        if (bound.isEmpty()) return state
        return state.copy(players = state.players.map { player -> bound[player.player]?.let { resolved(player, it) } ?: player })
    }

    private fun resolved(player: PlayerState, bound: PlayerChords): PlayerState =
        presses.getOrPut(player.player) { ChordPresses(nowMs) }.resolve(player, bound.chords)
}
