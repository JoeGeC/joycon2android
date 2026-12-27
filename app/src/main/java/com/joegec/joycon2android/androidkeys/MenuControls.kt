package com.joegec.joycon2android.androidkeys

import com.joegec.joycon2android.buttonmapping.HoldCombo
import com.joegec.joycon2android.buttonmapping.KeyBindings
import com.joegec.joycon2android.buttonmapping.MappingSource
import com.joegec.joycon2android.gamepad.keyboard.KeyboardFrame
import com.joegec.joycon2android.model.AppUiState
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Hands a player's whole controller to menus while their combo has it on: docs/virtual-gamepad.md#menu-controls */
class MenuControls(
    private val acting: StateFlow<Boolean>,
    private val combos: StateFlow<Map<PlayerNumber, KeyBindings<HoldCombo>>>,
    private val keyboardEnabled: StateFlow<Boolean>,
    private val nowMs: () -> Long,
    private val confirmPress: (PlayerState) -> Unit,
) {
    private class Hold(val sinceMs: Long, val acted: Boolean = false)

    private val holds = mutableMapOf<PlayerNumber, Hold>()
    private var held = emptyMap<PlayerNumber, KeyboardFrame>()

    private val _players = MutableStateFlow(emptySet<PlayerNumber>())
    val players: StateFlow<Set<PlayerNumber>> = _players.asStateFlow()

    fun route(state: AppUiState): MenuFrame {
        if (!acting.value) return passing(state)
        val bound = state.activePlayers.map { it.player }.filterTo(mutableSetOf()) { keyboardEnabled.value && comboOf(it) != null }
        holds.keys.retainAll(bound)
        _players.value = _players.value intersect bound
        if (bound.isEmpty()) return passing(state)

        val withoutCombos = state.players.map { if (it.player in bound) withoutCombo(it) else it }
        val inMenus = _players.value
        held = withoutCombos.filter { it.player in inMenus }
            .associate { it.player to MenuKeys.of(it, held[it.player]?.keys.orEmpty()) }
        return MenuFrame(
            state = state.copy(players = withoutCombos.map { if (it.player in inMenus) it.atRest() else it }),
            keyboard = KeyboardFrame(
                androidKeys = held.values.flatMapTo(mutableSetOf()) { it.androidKeys },
                keys = held.values.flatMapTo(mutableSetOf()) { it.keys },
            ),
        )
    }

    private fun passing(state: AppUiState): MenuFrame {
        held = emptyMap()
        return MenuFrame(state, KeyboardFrame())
    }

    /** Withheld while held, then played as a one-frame tap if let go before it acted. */
    private fun withoutCombo(player: PlayerState): PlayerState {
        val id = player.player
        val combo = comboOf(id) ?: return player
        val buttons = combo.sources.filterIsInstance<MappingSource.Button>().mapTo(mutableSetOf()) { it.button.id }
        val hold = holds[id] ?: if (combo.heldBy(player)) Hold(nowMs()) else return player
        if (player.pressed.none { it in buttons }) {
            holds -= id
            return if (hold.acted) player else player.withPressed(buttons)
        }
        val acts = !hold.acted && combo.heldBy(player) && nowMs() - hold.sinceMs >= combo.holdMillis
        if (acts) switch(player)
        holds[id] = Hold(hold.sinceMs, hold.acted || acts)
        return combos.value.getValue(id).withheldFrom(player)
    }

    private fun switch(player: PlayerState) {
        val id = player.player
        _players.value = if (id in _players.value) _players.value - id else _players.value + id
        confirmPress(player)
    }

    private fun comboOf(player: PlayerNumber): HoldCombo? = combos.value[player]?.sources?.keys?.firstOrNull()
}
