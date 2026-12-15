package com.joegec.joycon2android.buttonmapping

/** [held] is as stored, null while unset: [PointerOptions.resolve] reads it by the held controller. */
data class JoyconMouseSetup(
    val held: HeldPointer? = null,
    val desk: Boolean = true,
    val speedPercent: Int = DEFAULT_POINTER_SPEED_PERCENT,
    val stick: StickSource = StickSource.LEFT_STICK,
)
