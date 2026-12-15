package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.JoyconMouseSetup
import com.joegec.joycon2android.buttonmapping.KeyBindings
import com.joegec.joycon2android.buttonmapping.MappingSource
import com.joegec.joycon2android.buttonmapping.PointerControl
import com.joegec.joycon2android.buttonmapping.StickSource
import com.joegec.joycon2android.buttonmapping.pointerControls
import com.joegec.joycon2android.buttonmapping.resolve
import com.joegec.joycon2android.gamepad.mouse.ScrollAxes
import com.joegec.joycon2android.gamepad.mouse.pointerStick
import com.joegec.joycon2android.model.MouseAction
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import kotlinx.coroutines.flow.StateFlow

/** Whether each player's Joy-Con mouse is on, and what moves its pointer: docs/virtual-gamepad.md#mouse-on-and-off */
class MouseModes(
    private val setups: StateFlow<Map<PlayerNumber, JoyconMouseSetup>>,
    private val console: StateFlow<Console>,
) {
    // Set by the combo and kept through a change of Desk, Stick or game; unset, a mouse starts where its choice does.
    @Volatile
    private var chosen = emptyMap<PlayerNumber, Boolean>()

    /** Null for a player not using the mouse. A controller that can't point as chosen points with its stick. */
    fun setupOf(player: PlayerState): JoyconMouseSetup? {
        val setup = setups.value[player.player] ?: return null
        return setup.copy(control = player.pointerControls.resolve(setup.control))
    }

    fun isOn(player: PlayerState): Boolean {
        val setup = setupOf(player) ?: return false
        return chosen[player.player] ?: startsOn(setup.control)
    }

    fun switch(player: PlayerState) {
        if (setupOf(player) == null) return
        chosen = chosen + (player.player to !isOn(player))
    }

    /** A player who leaves starts where their choice does when they're back. */
    fun keepOnly(players: List<PlayerState>) {
        val present = players.mapTo(mutableSetOf()) { it.player }
        if (!present.containsAll(chosen.keys)) chosen = chosen.filterKeys { it in present }
    }

    fun pointsWithStick(player: PlayerState): Boolean = isOn(player) && setupOf(player)?.control == PointerControl.STICK

    fun pointsWithMotion(player: PlayerState): Boolean = isOn(player) && setupOf(player)?.control == PointerControl.MOTION

    /** A stick or motion pointer spends the controller itself, so its buttons go to the mouse. */
    fun pointsWithController(player: PlayerState): Boolean = pointsWithStick(player) || pointsWithMotion(player)

    /** In Mouse & keys the pad, switched on, is the player's to keep. */
    fun takesThePad(player: PlayerState): Boolean = pointsWithController(player) && console.value != Console.PC

    fun movesOnDesk(player: PlayerState): Boolean = isOn(player) && setupOf(player)?.control == PointerControl.DESK

    /** Null unless the stick points. */
    fun pointerStickOf(player: PlayerState): StickSource? =
        setupOf(player)?.takeIf { pointsWithStick(player) }?.let { player.pointerStick(it.stick) }

    /** docs/virtual-gamepad.md#stick-pointer */
    fun actingBindings(player: PlayerState, bindings: KeyBindings<MouseAction>): KeyBindings<MouseAction> {
        val holding = if (pointsWithMotion(player)) bindings else bindings.without(MouseAction.PAUSE_HOLD)
        return stickBindings(player, holding)
    }

    private fun stickBindings(player: PlayerState, bindings: KeyBindings<MouseAction>): KeyBindings<MouseAction> {
        val stick = pointerStickOf(player) ?: return bindings.without(MouseAction.SCROLL_HOLD)
        val pointing = bindings.withoutStick(stick)
        return if (scrollHeldBack(player, bindings)) SCROLL_ROWS.fold(pointing) { held, row -> held.without(row) } else pointing
    }

    /** While hold to scroll is held, scroll rows on the pointer stick turn it into wheels. */
    fun scrollAxesWithPointer(player: PlayerState, bindings: KeyBindings<MouseAction>): ScrollAxes {
        val stick = pointerStickOf(player) ?: return ScrollAxes.NONE
        if (!holdsScroll(player, bindings)) return ScrollAxes.NONE
        fun onPointer(rows: List<MouseAction>) = rows.any { row ->
            bindings.sources[row].orEmpty().any { it is MappingSource.Stick && it.stick == stick }
        }
        return ScrollAxes(vertical = onPointer(VERTICAL_ROWS), horizontal = onPointer(HORIZONTAL_ROWS))
    }

    fun holdsPause(player: PlayerState, bindings: KeyBindings<MouseAction>): Boolean =
        MouseAction.PAUSE_HOLD in bindings.heldKeys(player)

    private fun scrollHeldBack(player: PlayerState, bindings: KeyBindings<MouseAction>) =
        MouseAction.SCROLL_HOLD in bindings.sources && !holdsScroll(player, bindings)

    private fun holdsScroll(player: PlayerState, bindings: KeyBindings<MouseAction>) =
        MouseAction.SCROLL_HOLD in bindings.heldKeys(player)

    /** Players whose combo has their mouse away from where it starts. */
    fun status(players: List<PlayerState>): MouseModeStatus {
        val moved = players.filter { player ->
            val setup = setupOf(player)
            setup != null && chosen[player.player]?.let { it != startsOn(setup.control) } == true
        }
        val (on, off) = moved.partition(::isOn)
        return MouseModeStatus(on = on.mapTo(mutableSetOf()) { it.player }, off = off.mapTo(mutableSetOf()) { it.player })
    }

    private fun startsOn(control: PointerControl) = control == PointerControl.DESK || console.value == Console.PC

    private companion object {
        val VERTICAL_ROWS = listOf(MouseAction.SCROLL_UP, MouseAction.SCROLL_DOWN)
        val HORIZONTAL_ROWS = listOf(MouseAction.SCROLL_LEFT, MouseAction.SCROLL_RIGHT)
        val SCROLL_ROWS = VERTICAL_ROWS + HORIZONTAL_ROWS
    }
}
