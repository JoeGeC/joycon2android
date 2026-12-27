package com.joegec.joycon2android.model

/** docs/virtual-gamepad.md#grip */
object UprightMapper {

    // The one stick is the pad's left stick on either side, so its click is LS.
    fun remapButtons(pressed: Set<String>): Set<String> =
        SingleJoyconMapper.remapRails(pressed)
            .mapTo(mutableSetOf()) { if (it == JoyconButton.RS.id) JoyconButton.LS.id else it }
}
