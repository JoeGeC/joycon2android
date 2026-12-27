package com.joegec.joycon2android.buttonmapping.preset

import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.JoyconSide

/** Right only: an upright left Joy-Con's cluster is a D-pad. */
object AndroidUprightXboxMapping : MappingPreset {
    override val id = "UPRIGHT_XBOX"
    override val console = Console.ANDROID
    override val sides = setOf(JoyconSide.RIGHT)

    override fun entries(side: JoyconSide) =
        AndroidUprightMapping.entries(side) + AndroidXboxMapping.swapped(AndroidUprightMapping.buttons(side))
}
