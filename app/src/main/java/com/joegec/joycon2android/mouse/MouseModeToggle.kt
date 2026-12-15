package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.androidkeys.OutputBindings
import com.joegec.joycon2android.buttonmapping.MouseCombo
import com.joegec.joycon2android.buttonmapping.MouseComboAction
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState

/** Tells [onHeld] each time a player holds a mouse combo long enough: docs/virtual-gamepad.md#mouse-on-and-off */
class MouseModeToggle(
    private val combos: OutputBindings<MouseCombo>,
    private val nowMillis: () -> Long,
    private val onHeld: (PlayerState, MouseComboAction) -> Unit,
) {
    private val heldSince = mutableMapOf<PlayerNumber, Long>()

    // Toggled this hold, so holding on doesn't toggle again.
    private val latched = mutableSetOf<PlayerNumber>()

    fun onFrame(players: List<PlayerState>) {
        val present = players.mapTo(mutableSetOf()) { it.player }
        heldSince.keys.retainAll(present)
        latched.retainAll(present)
        val now = nowMillis()
        players.forEach { onFrame(it, now) }
    }

    private fun onFrame(player: PlayerState, now: Long) {
        val id = player.player
        val held = combos.of(player).sources.keys.filter { it.hold.heldBy(player) }
        if (held.isEmpty()) {
            heldSince -= id
            latched -= id
            return
        }
        if (id in latched) return
        if (now - heldSince.getOrPut(id) { now } < held.minOf { it.hold.holdMillis }) return
        latched += id
        // A combo inside a longer one also holds; the longer is the one meant.
        onHeld(player, held.maxBy { it.hold.sources.size }.action)
    }
}
