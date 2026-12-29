package com.joegec.joycon2android.frames

import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.ObserveChordsUseCase
import com.joegec.joycon2android.buttonmapping.ObserveControllerMappingUseCase
import com.joegec.joycon2android.buttonmapping.ObserveHeldSidewaysUseCase
import com.joegec.joycon2android.buttonmapping.ObserveRumbleStrengthsUseCase
import com.joegec.joycon2android.buttonmapping.PlayerBody
import com.joegec.joycon2android.buttonmapping.PlayerChords
import com.joegec.joycon2android.emulator.EdenSingleJoycons
import com.joegec.joycon2android.gamepad.AndroidPadLayout
import com.joegec.joycon2android.gamepad.GamepadFrame
import com.joegec.joycon2android.gamepad.ObserveAndroidPadLayoutsUseCase
import com.joegec.joycon2android.gamepad.ObserveUnreadHomeUseCase
import com.joegec.joycon2android.gamepad.UnreadHome
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

/** What the game being played's mapping does to each pad and DSU frame, and its rumble. */
class GameFrames(
    private val scope: CoroutineScope,
    observeControllerMapping: ObserveControllerMappingUseCase,
    observeRumbleStrengths: ObserveRumbleStrengthsUseCase,
    observeHeldSideways: ObserveHeldSidewaysUseCase,
    observeChords: ObserveChordsUseCase,
    private val edenSingleJoycons: EdenSingleJoycons,
    private val uprightJoycons: UprightJoycons,
    private val console: StateFlow<Console>,
    private val activeBodies: StateFlow<List<PlayerBody>>,
) {
    private val unreadHome: StateFlow<UnreadHome> =
        perBody(UnreadHome.NONE, ObserveUnreadHomeUseCase(observeControllerMapping)::invoke)
    private val androidPadLayouts: StateFlow<Map<PlayerNumber, AndroidPadLayout>> =
        perBody(emptyMap(), ObserveAndroidPadLayoutsUseCase(observeControllerMapping, observeHeldSideways)::invoke)
    val chords: StateFlow<Map<PlayerNumber, PlayerChords>> = perBody(emptyMap(), observeChords::invoke)
    val rumbleStrengths: StateFlow<Map<PlayerNumber, Int>> = perBody(emptyMap(), observeRumbleStrengths::invoke)

    fun forGame(frame: GamepadFrame): GamepadFrame {
        val marked = asHeldInGame(frame.state)
        return unreadHome.value.withheldFrom(frame.copy(state = marked, remapped = androidPadLayouts.value[marked.player]?.padFor(marked)))
    }

    fun forDsu(state: PlayerState): PlayerState = asHeldInGame(state)

    private fun asHeldInGame(state: PlayerState): PlayerState =
        edenSingleJoycons.markedFor(console.value, uprightJoycons.forGame(chords.value[state.player]?.carriedBy(state) ?: state))

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> perBody(initial: T, observe: (Console, List<PlayerBody>) -> Flow<T>): StateFlow<T> =
        combine(console, activeBodies, ::Pair)
            .flatMapLatest { (console, bodies) -> observe(console, bodies) }
            .stateIn(scope, SharingStarted.Eagerly, initial)
}
