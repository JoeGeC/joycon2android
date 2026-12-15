package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.PlayerState

/** How a controller can move the pointer: the desk needs the Joy-Con 2's sensor, motion a gyroscope. */
data class PointerOptions(val desk: Boolean, val held: Set<HeldPointer>) {

    /** Unset, off where the desk can point and the stick where it can't; else [stored], or the stick if it can't. */
    fun resolve(stored: HeldPointer?): HeldPointer = when {
        stored == null -> if (desk) HeldPointer.OFF else HeldPointer.STICK
        stored in held -> stored
        else -> HeldPointer.STICK
    }

    /** Empty when [choice] is what unset reads as, so the body still matches its layout. */
    fun entryFor(choice: HeldPointer): String = if (choice == resolve(null)) "" else choice.name

    /** Toggle Stick/Motion flips between these two. */
    val canSwitch: Boolean get() = HeldPointer.STICK in held && HeldPointer.MOTION in held

    /** The held pointers [entries] can reach: its own, and the other one Toggle Stick/Motion flips to. */
    fun reachable(entries: Map<String, String>): Set<HeldPointer> {
        val chosen = resolve(entries.heldPointer)
        if (chosen == HeldPointer.OFF) return emptySet()
        return if (canSwitch && entries.pointerSwitchBound) setOf(HeldPointer.STICK, HeldPointer.MOTION) else setOf(chosen)
    }

    companion object {
        /** For a body no one holds. */
        val ALL = PointerOptions(desk = true, held = HeldPointer.entries.toSet())
    }
}

val PlayerState.pointerOptions: PointerOptions
    get() = PointerOptions(
        desk = canMovePointer,
        held = buildSet {
            add(HeldPointer.OFF)
            add(HeldPointer.STICK)
            if (canPointWithMotion) add(HeldPointer.MOTION)
        },
    )
