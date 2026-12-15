package com.joegec.joycon2android.model

/**
 * [SCROLL_HOLD] turns the pointer stick into a wheel while held: docs/virtual-gamepad.md#stick-pointer.
 * [PAUSE_HOLD] stops a motion pointer while held: docs/virtual-gamepad.md#motion-pointer
 */
enum class MouseAction {
    LEFT_CLICK, RIGHT_CLICK, MIDDLE_CLICK, SCROLL_UP, SCROLL_DOWN, SCROLL_LEFT, SCROLL_RIGHT, SCROLL_HOLD, PAUSE_HOLD,
}
