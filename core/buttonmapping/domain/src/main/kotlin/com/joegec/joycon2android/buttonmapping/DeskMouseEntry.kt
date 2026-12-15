package com.joegec.joycon2android.buttonmapping

/** Stored among a body's bindings, so layouts save it. */
const val DESK_MOUSE_KEY = "MOUSE_DESK"

private const val OFF_ENTRY = "OFF"

/** Unset, a Joy-Con 2 standing on its rail moves the pointer. */
val Map<String, String>.deskMouse: Boolean get() = this[DESK_MOUSE_KEY] != OFF_ENTRY

/** Empty for the default, so the body still matches its layout. */
fun deskMouseEntry(on: Boolean): String = if (on) "" else OFF_ENTRY
