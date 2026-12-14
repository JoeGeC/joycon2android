package com.joegec.joycon2android.buttonmapping

/** What moves the pointer: docs/virtual-gamepad.md#mouse */
enum class PointerControl { DESK, STICK, MOTION }

/** Stored among a body's bindings, so layouts save it. */
const val POINTER_CONTROL_KEY = "MOUSE_POINTER"

/** Unset, the desk. */
val Map<String, String>.pointerControl: PointerControl
    get() = PointerControl.entries.firstOrNull { it.name == this[POINTER_CONTROL_KEY] } ?: PointerControl.DESK

/** What to store for [control]: empty for the default, so the body still matches its layout. */
fun pointerControlEntry(control: PointerControl): String = if (control == PointerControl.DESK) "" else control.name
