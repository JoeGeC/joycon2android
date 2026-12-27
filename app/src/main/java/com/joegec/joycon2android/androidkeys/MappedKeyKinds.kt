package com.joegec.joycon2android.androidkeys

import com.joegec.joycon2android.buttonmapping.KeyBindings
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.output.DeviceKeyKind

/** The kinds of device key some player's mapping uses. */
fun mappedKeyKinds(
    android: Map<PlayerNumber, KeyBindings<*>>,
    menuControls: Map<PlayerNumber, KeyBindings<*>>,
    keyboard: Map<PlayerNumber, KeyBindings<*>>,
    mouseUsers: Set<PlayerNumber>,
): Set<DeviceKeyKind> = buildSet {
    if (mouseUsers.isNotEmpty()) add(DeviceKeyKind.MOUSE)
    if (keyboard.anyBound()) add(DeviceKeyKind.KEYBOARD)
    if (android.anyBound() || menuControls.anyBound()) add(DeviceKeyKind.ANDROID)
}

private fun Map<PlayerNumber, KeyBindings<*>>.anyBound() = values.any { it.sources.isNotEmpty() }
