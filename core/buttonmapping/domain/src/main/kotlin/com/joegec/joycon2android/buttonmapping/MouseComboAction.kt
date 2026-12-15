package com.joegec.joycon2android.buttonmapping

/** What a held mouse combo does: docs/virtual-gamepad.md#mouse-on-and-off */
enum class MouseComboAction(val targetKey: String) {
    TOGGLE(MOUSE_MODE_KEY),
    SWITCH_POINTER(POINTER_SWITCH_KEY),
}
