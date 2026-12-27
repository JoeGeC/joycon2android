package com.joegec.joycon2android.buttonmapping

/** Its sources form one [HoldCombo]: docs/virtual-gamepad.md#menu-controls */
const val MENU_CONTROLS_KEY = "MENU_CONTROLS"
const val MENU_CONTROLS_HOLD_KEY = "MENU_CONTROLS_HOLD"

val Map<String, String>.menuControlsBound: Boolean get() = this[MENU_CONTROLS_KEY].orEmpty().toMappingSources().isNotEmpty()

val Map<String, String>.menuControlsHoldMillis: Int get() = toggleHoldMillis(MENU_CONTROLS_HOLD_KEY)

/** Buttons only, like Android keys. */
fun Map<String, String>.menuControlsCombo(): KeyBindings<HoldCombo> {
    val sources = this[MENU_CONTROLS_KEY].orEmpty().toMappingSources().filterIsInstance<MappingSource.Button>()
    if (sources.isEmpty()) return KeyBindings()
    return KeyBindings(mapOf(HoldCombo(sources, menuControlsHoldMillis.toLong()) to sources))
}
