package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.androidkeys.OutputBindings
import com.joegec.joycon2android.androidkeys.RoutedOutputs
import com.joegec.joycon2android.buttonmapping.withoutStick
import com.joegec.joycon2android.gamepad.mouse.MouseFrame
import com.joegec.joycon2android.gamepad.mouse.StickPointer
import com.joegec.joycon2android.gamepad.mouse.stickAsHeld
import com.joegec.joycon2android.model.AppUiState
import com.joegec.joycon2android.model.MouseAction
import com.joegec.joycon2android.model.PlayerNumber
import kotlinx.coroutines.flow.StateFlow

/**
 * Points with the stick of each player whose held pointer is the stick, switched on, and takes it from
 * the game; it waits while a Joy-Con is on the desk.
 * [mouseActions] are the mapping's, before [MouseModes.actingBindings]: docs/virtual-gamepad.md#stick-pointer
 */
class PointerStickRouter(
    private val enabled: StateFlow<Boolean>,
    private val modes: MouseModes,
    private val mouseActions: OutputBindings<MouseAction>,
    private val nowMs: () -> Long,
    private val push: (MouseFrame) -> Unit,
) {
    private val pointers = mutableMapOf<PlayerNumber, StickPointer>()

    fun route(state: AppUiState, routed: RoutedOutputs): RoutedOutputs {
        val sticks = if (enabled.value) {
            state.players.mapNotNull { player -> modes.pointerStickOf(player)?.let { player to it } }
        } else {
            emptyList()
        }
        pointers.keys.retainAll(sticks.map { it.first.player }.toSet())
        if (sticks.isEmpty()) return routed
        sticks.forEach { (player, stick) ->
            if (modes.deskHasPointer(player)) {
                pointers -= player.player
                return@forEach
            }
            val (x, y) = player.stickAsHeld(stick)
            val speed = modes.setupOf(player)?.speedPercent ?: return@forEach
            val scroll = modes.scrollAxesWithPointer(player, mouseActions.of(player))
            push(pointers.getOrPut(player.player) { StickPointer(nowMs) }.read(x, y, speed, scroll))
        }
        val byPlayer = sticks.associate { (player, stick) -> player.player to stick }
        return routed.copy(
            gamepad = routed.gamepad.map { frame ->
                byPlayer[frame.state.player]?.let { frame.copy(state = frame.state.withoutStick(it)) } ?: frame
            },
            dsu = routed.dsu.map { player -> byPlayer[player.player]?.let(player::withoutStick) ?: player },
        )
    }
}
