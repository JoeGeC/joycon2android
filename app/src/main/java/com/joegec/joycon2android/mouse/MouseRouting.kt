package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.androidkeys.HeldKeyRouter
import com.joegec.joycon2android.androidkeys.OutputBindings
import com.joegec.joycon2android.androidkeys.RoutedOutputs
import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.JoyconMouseSetup
import com.joegec.joycon2android.buttonmapping.KeyBindings
import com.joegec.joycon2android.buttonmapping.MouseCombo
import com.joegec.joycon2android.buttonmapping.MouseComboAction
import com.joegec.joycon2android.gamepad.mouse.MappedMouse
import com.joegec.joycon2android.gamepad.mouse.MouseFrame
import com.joegec.joycon2android.gamepad.mouse.restsOnDesk
import com.joegec.joycon2android.model.AppUiState
import com.joegec.joycon2android.model.MouseAction
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The Joy-Con mouse's part of each frame: docs/virtual-gamepad.md#mouse */
class MouseRouting(
    setups: StateFlow<Map<PlayerNumber, JoyconMouseSetup>>,
    private val console: StateFlow<Console>,
    resting: StateFlow<Set<PlayerNumber>>,
    acting: StateFlow<Boolean>,
    actionBindings: StateFlow<Map<PlayerNumber, KeyBindings<MouseAction>>>,
    comboBindings: StateFlow<Map<PlayerNumber, KeyBindings<MouseCombo>>>,
    enabled: StateFlow<Boolean>,
    nowMs: () -> Long,
    confirmPress: (PlayerState) -> Unit,
    push: (MouseFrame) -> Unit,
) {
    private val modes = MouseModes(setups, console, resting)
    private val mix = MouseMix(MappedMouse(nowMs), push)
    // With nothing that points, the game keeps the combos.
    private val combos = OutputBindings(acting, comboBindings, actsFor = modes::canToggle, adjust = modes::actingCombos)
    private val toggle = MouseModeToggle(combos, nowMs) { player, action ->
        when (action) {
            MouseComboAction.TOGGLE -> modes.switch(player)
            MouseComboAction.SWITCH_POINTER -> modes.switchPointer(player)
        }
        confirmPress(player)
    }
    private val deskRouter = MouseRouter(enabled, modes::movesOnDesk, mix::add)

    // In a game, clicks act only while the controller is the mouse: held and on, or on the desk.
    private val actionRouter = HeldKeyRouter(
        OutputBindings(acting, actionBindings, actsFor = ::clicks, adjust = modes::actingBindings),
    ) { held -> copy(mouseActions = held) }
    private val stickRouter = PointerStickRouter(enabled, modes, OutputBindings(acting, actionBindings), nowMs, mix::add)
    private val motionRouter = MotionPointerRouter(enabled, modes, OutputBindings(acting, actionBindings), nowMs, mix::add)
    private val comboHoldback = MouseComboHoldback(combos, modes)
    private val padRest = PadRest(modes)

    private val _status = MutableStateFlow(MouseModeStatus())
    val status: StateFlow<MouseModeStatus> = _status.asStateFlow()

    /** Sends this frame's mouse report, and returns [routed] without what the mouse took. */
    fun route(state: AppUiState, routed: RoutedOutputs): RoutedOutputs {
        modes.keepOnly(state.activePlayers)
        toggle.onFrame(state.activePlayers)
        _status.value = modes.status(state.activePlayers)
        deskRouter.route(state)
        motionRouter.route(state)
        return actionRouter.route(state, routed)
            .let { stickRouter.route(state, it) }
            .let { comboHoldback.route(state, it) }
            .let { padRest.route(state, it) }
            .also { mix.send(it.mouseActions) }
    }

    private fun clicks(player: PlayerState): Boolean = modes.isOn(player) &&
        (console.value == Console.PC || modes.pointsWithController(player) || (modes.movesOnDesk(player) && player.restsOnDesk))
}
