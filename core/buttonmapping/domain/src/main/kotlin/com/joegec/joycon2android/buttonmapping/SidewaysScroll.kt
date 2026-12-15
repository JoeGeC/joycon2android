package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.MouseAction

/**
 * Scroll left/right that [own] leaves unset sit beside the resolved Scroll up, so a layout from before
 * they existed scrolls sideways on its own scroll stick, and not at all if it scrolls with buttons.
 */
internal fun Map<String, String>.withSidewaysScrollBesideVertical(own: Map<String, String>): Map<String, String> {
    val stick = this[MouseAction.SCROLL_UP.targetKey].orEmpty().toMappingSources()
        .firstNotNullOfOrNull { (it as? MappingSource.Stick)?.stick }
    val unset = SIDEWAYS.filterKeys { it.targetKey !in own }
    return this + unset.entries.associate { (action, direction) ->
        action.targetKey to (stick?.let { MappingSource.Stick(it, direction).id } ?: "")
    }
}

private val SIDEWAYS = mapOf(MouseAction.SCROLL_LEFT to StickDirection.LEFT, MouseAction.SCROLL_RIGHT to StickDirection.RIGHT)
