package com.joegec.joycon2android.gamepad.mouse

/** Which of a stick's axes turn a wheel while it scrolls. */
data class ScrollAxes(val vertical: Boolean, val horizontal: Boolean) {
    val any: Boolean get() = vertical || horizontal

    companion object {
        val NONE = ScrollAxes(vertical = false, horizontal = false)
    }
}
