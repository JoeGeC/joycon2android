package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.AndroidKey
import com.joegec.joycon2android.model.KeyboardKey
import com.joegec.joycon2android.model.MouseAction

/** The desk takes nothing; a stick takes its stick and hold to scroll, motion its pause. [held] is what can point in the hands. */
fun Map<String, String>.mouseClashes(side: JoyconSide, held: Set<HeldPointer>): List<MouseClash> = held.flatMap { pointer ->
    when (pointer) {
        HeldPointer.OFF -> emptyList()
        HeldPointer.STICK -> listOfNotNull(pointerStickClash(side), holdClash(MouseAction.SCROLL_HOLD))
        HeldPointer.MOTION -> listOfNotNull(holdClash(MouseAction.PAUSE_HOLD))
    }
}

private val KEY_TARGETS: List<String> =
    AndroidKey.entries.map { it.targetKey } + KeyboardKey.entries.map { it.targetKey }

private fun Map<String, String>.pointerStickClash(side: JoyconSide): MouseClash? {
    val stick = when (side) {
        JoyconSide.LEFT -> StickSource.LEFT_STICK
        JoyconSide.RIGHT -> StickSource.RIGHT_STICK
        JoyconSide.DUAL, JoyconSide.GAMECUBE -> pointerStickChoice
    }
    val others = KEY_TARGETS.filterTo(mutableSetOf()) { target ->
        sourcesOf(target).any { it is MappingSource.Stick && it.stick == stick }
    }
    return if (others.isEmpty()) null else MouseClash.PointerStick(stick, others)
}

private fun Map<String, String>.holdClash(action: MouseAction): MouseClash? {
    val hold = sourcesOf(action.targetKey).mapTo(mutableSetOf()) { it.id }
    if (hold.isEmpty()) return null
    val candidates = KEY_TARGETS + MouseAction.entries.filter { it !in HOLDS }.map { it.targetKey }
    val others = candidates.filterTo(mutableSetOf()) { target -> sourcesOf(target).any { it.id in hold } }
    return if (others.isEmpty()) null else MouseClash.Hold(action, hold, others)
}

// Each acts in its own held pointer, so they never clash with each other.
private val HOLDS = setOf(MouseAction.SCROLL_HOLD, MouseAction.PAUSE_HOLD)

private fun Map<String, String>.sourcesOf(target: String): List<MappingSource> = this[target].orEmpty().toMappingSources()
