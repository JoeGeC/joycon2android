package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.MouseAction

/** Something a stick or motion mouse takes that a device key also uses: docs/virtual-gamepad.md#clashes */
sealed interface MouseClash {
    /** The device-key targets that fire alongside the mouse. */
    val others: Set<String>

    data class PointerStick(val stick: StickSource, override val others: Set<String>) : MouseClash

    /** [action] is [MouseAction.SCROLL_HOLD] or [MouseAction.PAUSE_HOLD]. */
    data class Hold(val action: MouseAction, val sourceIds: Set<String>, override val others: Set<String>) : MouseClash
}
