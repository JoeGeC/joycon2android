package com.joegec.joycon2android.frames

import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.ObserveHeldSidewaysUseCase
import com.joegec.joycon2android.buttonmapping.PlayerBody
import com.joegec.joycon2android.buttonmapping.body
import com.joegec.joycon2android.buttonmapping.padFollowsGrip
import com.joegec.joycon2android.model.AppUiState
import com.joegec.joycon2android.model.PlayerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Marks the lone Joy-Cons held upright: docs/virtual-gamepad.md#grip */
class UprightJoycons(
    scope: CoroutineScope,
    private val observeHeldSideways: ObserveHeldSidewaysUseCase,
    private val console: StateFlow<Console>,
    activeBodies: StateFlow<List<PlayerBody>>,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    private val upright: StateFlow<Set<PlayerBody>> = combine(console, activeBodies, ::Pair)
        .flatMapLatest { (console, bodies) -> uprightOf(console, bodies.filter { it.side.isLone }) }
        .stateIn(scope, SharingStarted.Eagerly, emptySet())

    fun marked(state: AppUiState): AppUiState =
        if (upright.value.isEmpty()) state
        else state.copy(players = state.players.map { if (it.body() in upright.value) it.copy(upright = true) else it })

    /** As the game's pad and motion have it. */
    fun forGame(state: PlayerState): PlayerState =
        if (console.value.padFollowsGrip) state else state.copy(upright = false)

    private fun uprightOf(console: Console, bodies: List<PlayerBody>): Flow<Set<PlayerBody>> {
        if (bodies.isEmpty()) return flowOf(emptySet())
        return combine(bodies.map { body -> observeHeldSideways(console, body).map { sideways -> body.takeUnless { sideways } } }) {
            it.filterNotNull().toSet()
        }
    }
}
