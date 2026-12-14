package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.androidkeys.OutputBindings
import com.joegec.joycon2android.buttonmapping.HoldCombo
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState

/** Tells [onToggled] each time a player holds their mouse mode combo long enough: docs/virtual-gamepad.md#mouse-on-and-off */
class MouseModeToggle(
    private val combos: OutputBindings<HoldCombo>,
    private val nowMillis: () -> Long,
    private val onToggled: (PlayerState) -> Unit,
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
        val held = combos.of(player).sources.keys.filter { it.heldBy(player) }
        if (held.isEmpty()) {
            heldSince -= id
            latched -= id
            return
        }
        if (id in latched) return
        if (now - heldSince.getOrPut(id) { now } < held.minOf { it.holdMillis }) return
        latched += id
        onToggled(player)
    }
}
