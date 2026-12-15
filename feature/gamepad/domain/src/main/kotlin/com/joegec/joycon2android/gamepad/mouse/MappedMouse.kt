package com.joegec.joycon2android.gamepad.mouse

import com.joegec.joycon2android.model.MouseAction

/** The mapping's mouse actions as a frame: clicks held, and scrolls that step on press and repeat while held. */
class MappedMouse(nowMs: () -> Long) {

    private val wheel = RepeatingScroll(nowMs)
    private val pan = RepeatingScroll(nowMs)

    fun frame(held: Set<MouseAction>): MouseFrame = MouseFrame(
        wheel = wheel.detent(held.direction(MouseAction.SCROLL_UP, MouseAction.SCROLL_DOWN)),
        pan = pan.detent(held.direction(MouseAction.SCROLL_RIGHT, MouseAction.SCROLL_LEFT)),
        buttons = buttons(held),
    )

    private fun Set<MouseAction>.direction(positive: MouseAction, negative: MouseAction): Int =
        (if (positive in this) 1 else 0) - (if (negative in this) 1 else 0)

    private fun buttons(held: Set<MouseAction>): Set<MouseButton> = held.mapNotNullTo(mutableSetOf()) { action ->
        when (action) {
            MouseAction.LEFT_CLICK -> MouseButton.PRIMARY
            MouseAction.RIGHT_CLICK -> MouseButton.SECONDARY
            MouseAction.MIDDLE_CLICK -> MouseButton.MIDDLE
            MouseAction.SCROLL_UP, MouseAction.SCROLL_DOWN, MouseAction.SCROLL_LEFT, MouseAction.SCROLL_RIGHT,
            MouseAction.SCROLL_HOLD, MouseAction.PAUSE_HOLD -> null
        }
    }
}
