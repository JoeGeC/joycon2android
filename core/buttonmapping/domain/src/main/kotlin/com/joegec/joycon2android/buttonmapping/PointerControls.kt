package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.PlayerState

/** The desk needs the Joy-Con 2's mouse sensor and motion a gyroscope; any controller has a stick. */
val PlayerState.pointerControls: Set<PointerControl>
    get() = buildSet {
        if (canMovePointer) add(PointerControl.DESK)
        add(PointerControl.STICK)
        if (canPointWithMotion) add(PointerControl.MOTION)
    }

/** [chosen] where these controls allow it, otherwise the stick. */
fun Set<PointerControl>.resolve(chosen: PointerControl): PointerControl = if (chosen in this) chosen else PointerControl.STICK
