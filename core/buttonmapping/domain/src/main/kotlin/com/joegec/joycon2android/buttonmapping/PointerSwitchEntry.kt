package com.joegec.joycon2android.buttonmapping

/** Its sources form one [HoldCombo], held as long as the toggle combo's: docs/virtual-gamepad.md#mouse-on-and-off */
const val POINTER_SWITCH_KEY = "MOUSE_POINTER_SWITCH"

val Map<String, String>.pointerSwitchBound: Boolean get() = this[POINTER_SWITCH_KEY].orEmpty().toMappingSources().isNotEmpty()
