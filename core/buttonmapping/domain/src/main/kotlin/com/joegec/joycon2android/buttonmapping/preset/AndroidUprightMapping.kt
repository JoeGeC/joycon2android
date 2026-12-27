package com.joegec.joycon2android.buttonmapping.preset

import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.GRIP_KEY
import com.joegec.joycon2android.buttonmapping.Grip
import com.joegec.joycon2android.buttonmapping.JoyconSide
import com.joegec.joycon2android.buttonmapping.StickSource
import com.joegec.joycon2android.buttonmapping.gripEntry
import com.joegec.joycon2android.buttonmapping.physicalButtons
import com.joegec.joycon2android.buttonmapping.target.PadButton
import com.joegec.joycon2android.buttonmapping.target.PadStick
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.UprightMapper

/** [AndroidMapping] for a lone Joy-Con held upright: docs/virtual-gamepad.md#grip */
object AndroidUprightMapping : MappingPreset {
    override val id = "UPRIGHT"
    override val console = Console.ANDROID
    override val sides = setOf(JoyconSide.LEFT, JoyconSide.RIGHT)

    override fun entries(side: JoyconSide) =
        buttons(side).buttonEntries() + mapOf(PadStick.LStick to stickOf(side)).stickEntries() + (GRIP_KEY to gripEntry(Grip.UPRIGHT))

    internal fun buttons(side: JoyconSide): Map<PadButton, JoyconButton> =
        side.physicalButtons().mapNotNull { button ->
            val emitted = UprightMapper.remapButtons(setOf(button.id)).single()
            PadButton.entries.firstOrNull { it.slot.id == emitted }?.let { it to button }
        }.toMap()

    private fun stickOf(side: JoyconSide) = if (side == JoyconSide.LEFT) StickSource.LEFT_STICK else StickSource.RIGHT_STICK
}
