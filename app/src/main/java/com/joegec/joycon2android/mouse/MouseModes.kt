package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.JoyconMouseSetup
import com.joegec.joycon2android.buttonmapping.KeyBindings
import com.joegec.joycon2android.buttonmapping.MappingSource
import com.joegec.joycon2android.buttonmapping.PointerControl
import com.joegec.joycon2android.buttonmapping.StickSource
import com.joegec.joycon2android.gamepad.mouse.pointerStick
import com.joegec.joycon2android.model.MouseAction
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import kotlinx.coroutines.flow.StateFlow

/** Whether each player's Joy-Con mouse is on, and what moves its pointer: docs/virtual-gamepad.md#mouse-on-and-off */
class MouseModes(
    private val setups: StateFlow<Map<PlayerNumber, JoyconMouseSetup>>,
    private val console: StateFlow<Console>,
    private val flipped: StateFlow<Set<PlayerNumber>>,
) {
    /** Null for a player not using the mouse. A controller without the desk sensor points with its stick. */
    fun setupOf(player: PlayerState): JoyconMouseSetup? {
        val setup = setups.value[player.player] ?: return null
        return if (player.canMovePointer) setup else setup.copy(control = PointerControl.STICK)
    }

    fun isOn(player: PlayerState): Boolean {
        val setup = setupOf(player) ?: return false
        return startsOn(setup.control) != (player.player in flipped.value)
    }

    fun pointsWithStick(player: PlayerState): Boolean = isOn(player) && setupOf(player)?.control == PointerControl.STICK

    /** In Mouse & keys the pad, switched on, is the player's to keep. */
    fun takesThePad(player: PlayerState): Boolean = pointsWithStick(player) && console.value != Console.PC

    fun movesOnDesk(player: PlayerState): Boolean = isOn(player) && setupOf(player)?.control == PointerControl.DESK

    /** Null unless the stick points. */
    fun pointerStickOf(player: PlayerState): StickSource? =
        setupOf(player)?.takeIf { pointsWithStick(player) }?.let { player.pointerStick(it.stick) }

    /** docs/virtual-gamepad.md#stick-pointer */
    fun actingBindings(player: PlayerState, bindings: KeyBindings<MouseAction>): KeyBindings<MouseAction> {
        val stick = pointerStickOf(player) ?: return bindings.without(MouseAction.SCROLL_HOLD)
        val pointing = bindings.withoutStick(stick)
        return if (scrollHeldBack(player, bindings)) pointing.without(MouseAction.SCROLL_UP).without(MouseAction.SCROLL_DOWN) else pointing
    }

    /** While hold to scroll is held, a scroll row on the pointer stick turns it into the wheel. */
    fun scrollsWithPointer(player: PlayerState, bindings: KeyBindings<MouseAction>): Boolean {
        val stick = pointerStickOf(player) ?: return false
        return holdsScroll(player, bindings) && SCROLL_ROWS.any { row ->
            bindings.sources[row].orEmpty().any { it is MappingSource.Stick && it.stick == stick }
        }
    }

    private fun scrollHeldBack(player: PlayerState, bindings: KeyBindings<MouseAction>) =
        MouseAction.SCROLL_HOLD in bindings.sources && !holdsScroll(player, bindings)

    private fun holdsScroll(player: PlayerState, bindings: KeyBindings<MouseAction>) =
        MouseAction.SCROLL_HOLD in bindings.heldKeys(player)

    /** Players whose combo has moved their mouse from where it started. */
    fun status(players: List<PlayerState>): MouseModeStatus {
        val moved = players.filter { player -> setupOf(player) != null && player.player in flipped.value }
        val (on, off) = moved.partition(::isOn)
        return MouseModeStatus(on = on.mapTo(mutableSetOf()) { it.player }, off = off.mapTo(mutableSetOf()) { it.player })
    }

    private fun startsOn(control: PointerControl) = control == PointerControl.DESK || console.value == Console.PC

    private companion object {
        val SCROLL_ROWS = listOf(MouseAction.SCROLL_UP, MouseAction.SCROLL_DOWN)
    }
}
