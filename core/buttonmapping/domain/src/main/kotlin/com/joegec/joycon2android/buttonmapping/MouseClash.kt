package com.joegec.joycon2android.buttonmapping

/** Something the stick mouse takes that a device key also uses: docs/virtual-gamepad.md#clashes */
sealed interface MouseClash {
    /** The device-key targets that fire alongside the mouse. */
    val others: Set<String>

    data class PointerStick(val stick: StickSource, override val others: Set<String>) : MouseClash

    data class ScrollHold(val sourceIds: Set<String>, override val others: Set<String>) : MouseClash
}
