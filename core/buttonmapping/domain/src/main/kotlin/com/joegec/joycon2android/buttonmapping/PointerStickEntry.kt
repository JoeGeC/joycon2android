package com.joegec.joycon2android.buttonmapping

/** Which of two sticks points: docs/virtual-gamepad.md#stick-pointer. A lone Joy-Con points with its own. */
const val POINTER_STICK_KEY = "MOUSE_POINTER_STICK"

// Not the StickSource name, which reads as a legacy whole-stick route (LegacyStickRoutes).
private val STORED = mapOf(StickSource.LEFT_STICK to "LEFT", StickSource.RIGHT_STICK to "RIGHT")

val Map<String, String>.pointerStickChoice: StickSource
    get() = STORED.entries.firstOrNull { it.value == this[POINTER_STICK_KEY] }?.key ?: StickSource.LEFT_STICK

fun pointerStickEntry(stick: StickSource): String = STORED.getValue(stick)
