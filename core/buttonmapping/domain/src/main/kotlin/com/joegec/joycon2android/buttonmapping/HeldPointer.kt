package com.joegec.joycon2android.buttonmapping

/** What moves the pointer while the controller is in the player's hands: docs/virtual-gamepad.md#mouse */
enum class HeldPointer { OFF, STICK, MOTION }

/** Stored among a body's bindings, so layouts save it. Named for the Desk/Stick/Motion choice it replaced. */
const val HELD_POINTER_KEY = "MOUSE_POINTER"

/** Null while unset, which [PointerOptions.resolve] reads by the held controller. */
val Map<String, String>.heldPointer: HeldPointer?
    get() = HeldPointer.entries.firstOrNull { it.name == this[HELD_POINTER_KEY] }
