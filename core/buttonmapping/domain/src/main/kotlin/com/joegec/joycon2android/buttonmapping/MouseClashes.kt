package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.AndroidKey
import com.joegec.joycon2android.model.KeyboardKey
import com.joegec.joycon2android.model.MouseAction

/** Only while the stick points: on the desk neither the pointer stick nor hold to scroll acts. */
fun Map<String, String>.mouseClashes(side: JoyconSide, control: PointerControl): List<MouseClash> {
    if (control != PointerControl.STICK) return emptyList()
    return listOfNotNull(pointerStickClash(side), scrollHoldClash())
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

private fun Map<String, String>.scrollHoldClash(): MouseClash? {
    val hold = sourcesOf(MouseAction.SCROLL_HOLD.targetKey).mapTo(mutableSetOf()) { it.id }
    if (hold.isEmpty()) return null
    val candidates = KEY_TARGETS + MouseAction.entries.filter { it != MouseAction.SCROLL_HOLD }.map { it.targetKey }
    val others = candidates.filterTo(mutableSetOf()) { target -> sourcesOf(target).any { it.id in hold } }
    return if (others.isEmpty()) null else MouseClash.ScrollHold(hold, others)
}

private fun Map<String, String>.sourcesOf(target: String): List<MappingSource> = this[target].orEmpty().toMappingSources()
