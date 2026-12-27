package com.joegec.joycon2android.gamepad.mouse

import com.joegec.joycon2android.buttonmapping.StickSource
import com.joegec.joycon2android.model.PlayerState

/** [chosen] where there are two sticks; a lone Joy-Con's own otherwise: docs/virtual-gamepad.md#stick-pointer */
fun PlayerState.pointerStick(chosen: StickSource): StickSource = when {
    !isLone -> chosen
    left != null -> StickSource.LEFT_STICK
    else -> StickSource.RIGHT_STICK
}

/** [stick] as the player holds it; a lone Joy-Con's is on the pad's left stick, turned if sideways. */
fun PlayerState.stickAsHeld(stick: StickSource): Pair<Int, Int> {
    val pad = gamepad
    return if (isSideways || isUpright || stick == StickSource.LEFT_STICK) pad.leftStickX to pad.leftStickY
    else pad.rightStickX to pad.rightStickY
}
