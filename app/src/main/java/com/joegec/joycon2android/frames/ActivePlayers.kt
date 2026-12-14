package com.joegec.joycon2android.frames

import com.joegec.joycon2android.buttonmapping.PlayerBody
import com.joegec.joycon2android.buttonmapping.body
import com.joegec.joycon2android.model.AppUiState
import com.joegec.joycon2android.model.PlayerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The players with a controller, as of the last session frame. */
class ActivePlayers {

    @Volatile
    var players: List<PlayerState> = emptyList()
        private set

    private val _bodies = MutableStateFlow(emptyList<PlayerBody>())
    val bodies: StateFlow<List<PlayerBody>> = _bodies.asStateFlow()

    private val _any = MutableStateFlow(false)
    val any: StateFlow<Boolean> = _any.asStateFlow()

    fun update(state: AppUiState) {
        players = state.activePlayers
        _bodies.value = players.mapNotNull { it.body() }
        _any.value = players.isNotEmpty()
    }
}
