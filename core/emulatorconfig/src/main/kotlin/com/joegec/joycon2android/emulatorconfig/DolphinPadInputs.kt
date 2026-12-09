package com.joegec.joycon2android.emulatorconfig

import com.joegec.joycon2android.model.JoyconButton

/** Wire tokens: Dolphin's names for the virtual gamepad and its buttons. docs/virtual-gamepad.md#emulator-config */
object DolphinPadInputs {

    // GR and Chat are absent: no GameCube or Wii target is left for them, so their names were never captured.
    private val BUTTON_NAMES = mapOf(
        JoyconButton.A to "Button A",
        JoyconButton.B to "Button B",
        JoyconButton.Capture to "Button C",
        JoyconButton.X to "Button X",
        JoyconButton.Y to "Button Y",
        JoyconButton.GL to "Button Z",
        JoyconButton.L to "Button L1",
        JoyconButton.R to "Button R1",
        JoyconButton.ZL to "Button L2",
        JoyconButton.ZR to "Button R2",
        JoyconButton.LS to "Button L3",
        JoyconButton.RS to "Button R3",
        JoyconButton.Plus to "Start",
        JoyconButton.Minus to "Select",
        JoyconButton.Home to "Mode",
    )

    // The D-pad is the hat switch: Axis 15 = hat X, Axis 16 = hat Y.
    private val HAT_NAMES = mapOf(
        JoyconButton.Up to "Axis 16-",
        JoyconButton.Down to "Axis 16+",
        JoyconButton.Left to "Axis 15-",
        JoyconButton.Right to "Axis 15+",
    )

    /** [controllerNumber] is `InputDevice.getControllerNumber()`: docs/virtual-gamepad.md#device-identity */
    fun device(controllerNumber: Int, playerIndex: Int): String =
        "Android/$controllerNumber/Joy-Con Virtual Gamepad $playerIndex"

    fun nameOf(button: JoyconButton): String? = BUTTON_NAMES[button] ?: HAT_NAMES[button]
}
