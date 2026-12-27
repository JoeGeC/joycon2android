package com.joegec.joycon2android.buttonmapping.preset

import com.joegec.joycon2android.buttonmapping.GRIP_KEY
import com.joegec.joycon2android.buttonmapping.Grip
import com.joegec.joycon2android.buttonmapping.JoyconSide

/** Each shipped Android layout beside its counterpart in the other grip. */
internal object AndroidGripLayouts {

    private val pairs = listOf(
        mapOf(Grip.SIDEWAYS to AndroidMapping, Grip.UPRIGHT to AndroidUprightMapping),
        mapOf(Grip.SIDEWAYS to AndroidXboxMapping, Grip.UPRIGHT to AndroidUprightXboxMapping),
    )

    /** Null when [gameEntries] are the player's own, or already [grip]'s. */
    fun moved(gameEntries: Map<String, String>, side: JoyconSide, grip: Grip): MappingPreset? {
        val bound = gameEntries.filterValues { it.isNotEmpty() } - GRIP_KEY
        val pair = pairs.firstOrNull { layouts ->
            layouts.any { (from, layout) -> from != grip && side in layout.sides && layout.entries(side) - GRIP_KEY == bound }
        } ?: return null
        return pair.getValue(grip).takeIf { side in it.sides } ?: pairs.first().getValue(grip)
    }
}
