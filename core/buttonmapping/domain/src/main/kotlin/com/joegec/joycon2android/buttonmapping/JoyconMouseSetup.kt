package com.joegec.joycon2android.buttonmapping

data class JoyconMouseSetup(
    val control: PointerControl = PointerControl.DESK,
    val speedPercent: Int = DEFAULT_POINTER_SPEED_PERCENT,
    val stick: StickSource = StickSource.LEFT_STICK,
)
