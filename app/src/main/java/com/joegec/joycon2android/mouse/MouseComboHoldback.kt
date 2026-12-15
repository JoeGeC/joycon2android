package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.androidkeys.OutputBindings
import com.joegec.joycon2android.androidkeys.RoutedOutputs
import com.joegec.joycon2android.buttonmapping.HeldPointer
import com.joegec.joycon2android.buttonmapping.HoldCombo
import com.joegec.joycon2android.buttonmapping.MappingSource
import com.joegec.joycon2android.buttonmapping.MouseCombo
import com.joegec.joycon2android.model.AppUiState
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState

/**
 * Keeps a player's mouse combos from the game while one is held, then plays it as a tap if it
 * changed nothing: docs/virtual-gamepad.md#mouse-on-and-off
 */
class MouseComboHoldback(private val combos: OutputBindings<MouseCombo>, private val modes: MouseModes) {

    private class Hold(val modeBefore: Pair<Boolean, HeldPointer>, val buttonIds: Set<String>)

    private val holds = mutableMapOf<PlayerNumber, Hold>()
    private val taps = mutableMapOf<PlayerNumber, Set<String>>()

    fun route(state: AppUiState, routed: RoutedOutputs): RoutedOutputs {
        val present = state.players.mapTo(mutableSetOf()) { it.player }
        holds.keys.retainAll(present)
        state.players.forEach(::track)
        val tapping = taps.toMap().also { taps.clear() }
        return routed.copy(
            gamepad = routed.gamepad.map { it.copy(state = held(it.state, tapping)) },
            dsu = routed.dsu.map { held(it, tapping) },
        )
    }

    private fun track(player: PlayerState) {
        val bindings = combos.of(player)
        val combo = bindings.sources.keys
        val id = player.player
        val hold = holds[id]
        when {
            hold == null && combo.any { it.hold.heldBy(player) } ->
                holds[id] = Hold(modeOf(player), combo.flatMap { it.hold.buttonIds() }.toSet())
            hold != null && combo.none { c -> c.hold.sources.any { it.pressedOn(player) } } -> {
                holds -= id
                if (modeOf(player) == hold.modeBefore) taps[id] = hold.buttonIds
            }
        }
    }

    private fun held(state: PlayerState, tapping: Map<PlayerNumber, Set<String>>): PlayerState {
        val withheld = if (state.player in holds) combos.of(state).withheldFrom(state) else state
        return tapping[state.player]?.let(withheld::withPressed) ?: withheld
    }

    private fun modeOf(player: PlayerState) = modes.isOn(player) to modes.heldPointerOf(player)

    private fun HoldCombo.buttonIds() = sources.filterIsInstance<MappingSource.Button>().map { it.button.id }

    private fun MappingSource.pressedOn(player: PlayerState) = when (this) {
        is MappingSource.Button -> button.id in player.pressed
        is MappingSource.Stick -> HoldCombo(listOf(this)).heldBy(player)
    }
}
