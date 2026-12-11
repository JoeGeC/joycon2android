package com.joegec.joycon2android.buttonmapping

/** Stored among a body's bindings, empty at the default: docs/virtual-gamepad.md#stick-pointer */
const val POINTER_SPEED_KEY = "MOUSE_POINTER_SPEED"

const val DEFAULT_POINTER_SPEED_PERCENT = 50
val POINTER_SPEED_RANGE = 10..100
const val POINTER_SPEED_STEP = 5

val Map<String, String>.pointerSpeedPercent: Int
    get() = this[POINTER_SPEED_KEY]?.toIntOrNull()?.coerceIn(POINTER_SPEED_RANGE) ?: DEFAULT_POINTER_SPEED_PERCENT

fun pointerSpeedEntry(percent: Int): String = if (percent == DEFAULT_POINTER_SPEED_PERCENT) "" else percent.toString()
