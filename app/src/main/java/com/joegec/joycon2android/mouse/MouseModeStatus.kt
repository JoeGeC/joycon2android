package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.buttonmapping.HeldPointer
import com.joegec.joycon2android.model.PlayerNumber

/** [pointers] holds the players Toggle Stick/Motion has moved off their layout's held pointer. */
data class MouseModeStatus(
    val on: Set<PlayerNumber> = emptySet(),
    val off: Set<PlayerNumber> = emptySet(),
    val pointers: Map<PlayerNumber, HeldPointer> = emptyMap(),
)
