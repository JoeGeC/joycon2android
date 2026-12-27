package com.joegec.joycon2android.androidkeys

import com.joegec.joycon2android.gamepad.keyboard.KeyboardFrame
import com.joegec.joycon2android.model.AndroidKey
import com.joegec.joycon2android.model.GamepadState
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.KeyboardKey
import com.joegec.joycon2android.model.PlayerState
import kotlin.math.abs

/** What a player's buttons and stick press in a menu, turned to their grip: docs/virtual-gamepad.md#menu-controls */
object MenuKeys {

    private const val CENTER = 2048
    private const val PRESS_TILT = 1024
    private const val RELEASE_TILT = 717

    private val KEYS = mapOf(
        JoyconButton.Up to KeyboardKey.UP,
        JoyconButton.Down to KeyboardKey.DOWN,
        JoyconButton.Left to KeyboardKey.LEFT,
        JoyconButton.Right to KeyboardKey.RIGHT,
        JoyconButton.A to KeyboardKey.ENTER,
        JoyconButton.LS to KeyboardKey.ENTER,
    )

    private val ANDROID_KEYS = mapOf(
        JoyconButton.B to AndroidKey.BACK,
        JoyconButton.Minus to AndroidKey.BACK,
        JoyconButton.Home to AndroidKey.HOME,
    )

    // Its D-pad sits where A and B do on a right Joy-Con, and the stick moves.
    private val UPRIGHT_LEFT_FACE = mapOf(
        JoyconButton.Right.id to JoyconButton.A.id,
        JoyconButton.Down.id to JoyconButton.B.id,
        JoyconButton.Up.id to JoyconButton.X.id,
        JoyconButton.Left.id to JoyconButton.Y.id,
    )

    fun of(player: PlayerState, wasHeld: Set<KeyboardKey>): KeyboardFrame {
        val pad = player.gamepad
        val pressed = if (player.isUpright && player.left != null) pad.pressed.map { UPRIGHT_LEFT_FACE[it] ?: it } else pad.pressed
        return KeyboardFrame(
            androidKeys = ANDROID_KEYS.filterKeys { it.id in pressed }.values.toSet(),
            keys = KEYS.filterKeys { it.id in pressed }.values.toSet() + setOfNotNull(leaned(pad, wasHeld)),
        )
    }

    // One direction at a time, so a diagonal doesn't step twice.
    private fun leaned(pad: GamepadState, wasHeld: Set<KeyboardKey>): KeyboardKey? {
        val x = pad.leftStickX - CENTER
        val y = pad.leftStickY - CENTER
        val direction = when {
            abs(x) > abs(y) -> if (x > 0) KeyboardKey.RIGHT else KeyboardKey.LEFT
            else -> if (y > 0) KeyboardKey.UP else KeyboardKey.DOWN
        }
        val threshold = if (direction in wasHeld) RELEASE_TILT else PRESS_TILT
        return direction.takeIf { maxOf(abs(x), abs(y)) >= threshold }
    }
}
