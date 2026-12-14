package com.joegec.joycon2android.buttonmapping

/** Stored among a body's bindings in milliseconds, empty at the default; 0 toggles on a tap. */
const val MOUSE_TOGGLE_HOLD_KEY = "MOUSE_MODE_HOLD"

const val DEFAULT_TOGGLE_HOLD_MILLIS = 1_000
val TOGGLE_HOLD_RANGE_MILLIS = 0..1_000
const val TOGGLE_HOLD_STEP_MILLIS = 100

val Map<String, String>.mouseToggleHoldMillis: Int
    get() = this[MOUSE_TOGGLE_HOLD_KEY]?.toIntOrNull()?.coerceIn(TOGGLE_HOLD_RANGE_MILLIS) ?: DEFAULT_TOGGLE_HOLD_MILLIS

fun mouseToggleHoldEntry(millis: Int): String = if (millis == DEFAULT_TOGGLE_HOLD_MILLIS) "" else millis.toString()
