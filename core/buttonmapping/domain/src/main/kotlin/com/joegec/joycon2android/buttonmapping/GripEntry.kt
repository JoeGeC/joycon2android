package com.joegec.joycon2android.buttonmapping

/** Stored among a body's bindings, so layouts save it: docs/virtual-gamepad.md#grip */
const val GRIP_KEY = "GRIP"

val Map<String, String>.grip: Grip get() = if (this[GRIP_KEY] == Grip.UPRIGHT.name) Grip.UPRIGHT else Grip.SIDEWAYS

/** Empty for the default, so the body still matches its layout. */
fun gripEntry(grip: Grip): String = if (grip == Grip.SIDEWAYS) "" else grip.name
