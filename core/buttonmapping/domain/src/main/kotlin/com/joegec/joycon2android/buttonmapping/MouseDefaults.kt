package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.MouseAction

/**
 * Under every layout, so the Mouse rows and Toggle combo start bound. [control] moves a pair's scroll
 * onto its pointer stick: docs/virtual-gamepad.md#mouse
 */
internal fun mouseDefaults(side: JoyconSide, control: PointerControl): Map<String, String> {
    val left = side == JoyconSide.LEFT
    fun button(leftButton: JoyconButton, rightButton: JoyconButton) = MappingSource.Button(if (left) leftButton else rightButton).id
    val stick = if (left || (control == PointerControl.STICK && !side.isLone)) StickSource.LEFT_STICK else StickSource.RIGHT_STICK
    val pointerStick = if (side.isLone) emptyMap() else mapOf(POINTER_STICK_KEY to pointerStickEntry(StickSource.LEFT_STICK))
    return pointerStick + mapOf(
        MouseAction.LEFT_CLICK.targetKey to button(JoyconButton.L, JoyconButton.R),
        MouseAction.RIGHT_CLICK.targetKey to button(JoyconButton.ZL, JoyconButton.ZR),
        MouseAction.MIDDLE_CLICK.targetKey to button(JoyconButton.LS, JoyconButton.RS),
        MouseAction.SCROLL_UP.targetKey to MappingSource.Stick(stick, StickDirection.UP).id,
        MouseAction.SCROLL_DOWN.targetKey to MappingSource.Stick(stick, StickDirection.DOWN).id,
        MouseAction.SCROLL_LEFT.targetKey to MappingSource.Stick(stick, StickDirection.LEFT).id,
        MouseAction.SCROLL_RIGHT.targetKey to MappingSource.Stick(stick, StickDirection.RIGHT).id,
        MouseAction.SCROLL_HOLD.targetKey to holdButton(side).id,
        MouseAction.PAUSE_HOLD.targetKey to holdButton(side).id,
        MOUSE_MODE_KEY to button(JoyconButton.Capture, JoyconButton.Chat),
    )
}

// Scroll acts only in Stick and pause only in Motion, so they share one. A lone Joy-Con's is the button in A's place when held sideways.
private fun holdButton(side: JoyconSide) = MappingSource.Button(
    when (side) {
        JoyconSide.LEFT -> JoyconButton.Down
        JoyconSide.RIGHT -> JoyconButton.X
        JoyconSide.DUAL, JoyconSide.GAMECUBE -> JoyconButton.ZL
    },
)
