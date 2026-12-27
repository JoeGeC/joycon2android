package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.androidkeys.OutputBindings
import com.joegec.joycon2android.dsu.motion.GyroCalibrator
import com.joegec.joycon2android.dsu.motion.SidewaysMotion
import com.joegec.joycon2android.gamepad.mouse.MotionPointer
import com.joegec.joycon2android.gamepad.mouse.MouseFrame
import com.joegec.joycon2android.gamepad.mouse.PointerMotion
import com.joegec.joycon2android.model.AppUiState
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.MouseAction
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import com.joegec.joycon2android.model.Side
import kotlinx.coroutines.flow.StateFlow

/**
 * Points with the gyro of each player whose held pointer is motion, switched on, while neither Joy-Con
 * is on the desk. [mouseActions] are the
 * mapping's, before [MouseModes.actingBindings]: docs/virtual-gamepad.md#motion-pointer
 */
class MotionPointerRouter(
    private val enabled: StateFlow<Boolean>,
    private val modes: MouseModes,
    private val mouseActions: OutputBindings<MouseAction>,
    private val nowMs: () -> Long,
    private val push: (MouseFrame) -> Unit,
    private val calibrator: GyroCalibrator = GyroCalibrator(),
) {
    private val pointers = mutableMapOf<PlayerNumber, MotionPointer>()

    // A pair's frame comes with either Joy-Con's report, so the gyro's sample can repeat.
    private val lastPackets = mutableMapOf<PlayerNumber, Int>()

    fun route(state: AppUiState) {
        val pointing = if (enabled.value) state.players.filter { modes.pointsWithMotion(it) && !modes.deskHasPointer(it) } else emptyList()
        val players = pointing.mapTo(mutableSetOf()) { it.player }
        pointers.keys.retainAll(players)
        lastPackets.keys.retainAll(players)
        val now = nowMs()
        pointing.forEach { player ->
            val source = player.motionSource ?: return@forEach
            if (lastPackets.put(player.player, source.input.packetId) == source.input.packetId) return@forEach
            val speed = modes.setupOf(player)?.speedPercent ?: return@forEach
            val motion = PointerMotion.of(player.asHeld(calibrator.calibrate(source.address, source.input), source.side))
            val bindings = mouseActions.of(player)
            val paused = modes.holdsPause(player, bindings)
            val clicking = bindings.heldKeys(player).any { it in CLICKS }
            push(pointers.getOrPut(player.player, ::MotionPointer).read(motion, now, speed, paused, clicking))
        }
    }

    private fun PlayerState.asHeld(input: JoyconInput, side: Side) =
        if (isSideways) SidewaysMotion.turned(input, side) else input

    private companion object {
        val CLICKS = setOf(MouseAction.LEFT_CLICK, MouseAction.RIGHT_CLICK, MouseAction.MIDDLE_CLICK)
    }
}
