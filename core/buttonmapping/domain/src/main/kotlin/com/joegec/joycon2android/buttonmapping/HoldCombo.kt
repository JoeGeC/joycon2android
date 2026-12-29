package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.PlayerState

/** Sources that act only held together for [holdMillis], in the hardware's own axes like [KeyBindings]. */
data class HoldCombo(val sources: List<MappingSource>, val holdMillis: Long = 0) {

    fun heldBy(state: PlayerState): Boolean = sources.isNotEmpty() && sources.all { it.heldBy(state) }
}
