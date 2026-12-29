package com.joegec.joycon2android.androidkeys

import com.joegec.joycon2android.gamepad.keyboard.KeyboardFrame
import com.joegec.joycon2android.model.AndroidKey

/** Calls [onPress] once per Home press, however many frames hold it. */
class HomePresses(private val onPress: () -> Unit) {

    private var held = false

    fun onFrame(routed: RoutedOutputs, keyboard: KeyboardFrame) {
        val holds = AndroidKey.HOME in keyboard.androidKeys || routed.gamepad.any { AndroidKey.HOME in it.androidKeys }
        if (holds && !held) onPress()
        held = holds
    }
}
