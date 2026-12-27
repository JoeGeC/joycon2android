package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.HeldPointer
import com.joegec.joycon2android.buttonmapping.JoyconMouseSetup
import com.joegec.joycon2android.buttonmapping.KeyBindings
import com.joegec.joycon2android.buttonmapping.MappingSource
import com.joegec.joycon2android.buttonmapping.MouseCombo
import com.joegec.joycon2android.buttonmapping.MouseComboAction
import com.joegec.joycon2android.buttonmapping.StickSource
import com.joegec.joycon2android.buttonmapping.pointerOptions
import com.joegec.joycon2android.gamepad.mouse.ScrollAxes
import com.joegec.joycon2android.gamepad.mouse.pointerStick
import com.joegec.joycon2android.gamepad.mouse.restsOnDesk
import com.joegec.joycon2android.model.MouseAction
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Whether each player's mouse is on, and what their hands point with: docs/virtual-gamepad.md#mouse-on-and-off */
class MouseModes(
    private val setups: StateFlow<Map<PlayerNumber, JoyconMouseSetup>>,
    private val console: StateFlow<Console>,
    /** Players whose mouse waits while they use menu controls. */
    private val resting: StateFlow<Set<PlayerNumber>> = MutableStateFlow(emptySet()),
) {
    // Set by the combos and kept through a change of layout or game; unset, a player's starts as their layout does.
    @Volatile
    private var chosen = emptyMap<PlayerNumber, Boolean>()

    @Volatile
    private var switched = emptyMap<PlayerNumber, HeldPointer>()

    fun setupOf(player: PlayerState): JoyconMouseSetup? = setups.value[player.player]

    /** What the hands point with, as the controller allows; [HeldPointer.OFF] for a player not using the mouse. */
    fun heldPointerOf(player: PlayerState): HeldPointer {
        val setup = setupOf(player) ?: return HeldPointer.OFF
        return switched[player.player] ?: player.pointerOptions.resolve(setup.held)
    }

    fun hasHeldPointer(player: PlayerState): Boolean = heldPointerOf(player) != HeldPointer.OFF

    private fun hasDesk(player: PlayerState): Boolean = setupOf(player)?.desk == true && player.pointerOptions.desk

    /** Something can point, so Toggle on/off has something to switch. */
    fun canToggle(player: PlayerState): Boolean = hasHeldPointer(player) || hasDesk(player)

    /** The whole mouse, desk and held pointer together. */
    fun isOn(player: PlayerState): Boolean =
        player.player !in resting.value && canToggle(player) && (chosen[player.player] ?: startsOn(player))

    fun switch(player: PlayerState) {
        if (!canToggle(player)) return
        chosen = chosen + (player.player to !isOn(player))
    }

    /** Flips between the stick and motion, and turns the held pointer on. */
    fun switchPointer(player: PlayerState) {
        if (!player.pointerOptions.canSwitch) return
        val next = when (heldPointerOf(player)) {
            HeldPointer.STICK -> HeldPointer.MOTION
            HeldPointer.MOTION -> HeldPointer.STICK
            HeldPointer.OFF -> return
        }
        switched = switched + (player.player to next)
        chosen = chosen + (player.player to true)
    }

    /** A player who leaves starts as their layout does when they're back. */
    fun keepOnly(players: List<PlayerState>) {
        val present = players.mapTo(mutableSetOf()) { it.player }
        if (!present.containsAll(chosen.keys)) chosen = chosen.filterKeys { it in present }
        if (!present.containsAll(switched.keys)) switched = switched.filterKeys { it in present }
    }

    fun pointsWithStick(player: PlayerState): Boolean = isOn(player) && heldPointerOf(player) == HeldPointer.STICK

    fun pointsWithMotion(player: PlayerState): Boolean = isOn(player) && heldPointerOf(player) == HeldPointer.MOTION

    /** A held pointer spends the controller itself, so its buttons go to the mouse. */
    fun pointsWithController(player: PlayerState): Boolean = isOn(player) && hasHeldPointer(player)

    /** In Mouse & keys the pad, switched on, is the player's to keep. */
    fun takesThePad(player: PlayerState): Boolean = pointsWithController(player) && console.value != Console.PC

    fun movesOnDesk(player: PlayerState): Boolean = isOn(player) && hasDesk(player)

    /** A Joy-Con on the desk moves the pointer, so the held pointer waits. */
    fun deskHasPointer(player: PlayerState): Boolean = movesOnDesk(player) && player.restsOnDesk

    /** Null unless the stick points. */
    fun pointerStickOf(player: PlayerState): StickSource? =
        setupOf(player)?.takeIf { pointsWithStick(player) }?.let { player.pointerStick(it.stick) }

    /** docs/virtual-gamepad.md#stick-pointer */
    fun actingBindings(player: PlayerState, bindings: KeyBindings<MouseAction>): KeyBindings<MouseAction> {
        val holding = if (pointsWithMotion(player)) bindings else bindings.without(MouseAction.PAUSE_HOLD)
        return stickBindings(player, holding)
    }

    /** Toggle Stick/Motion acts only for a held pointer, where the controller can point both ways. */
    fun actingCombos(player: PlayerState, combos: KeyBindings<MouseCombo>): KeyBindings<MouseCombo> {
        if (hasHeldPointer(player) && player.pointerOptions.canSwitch) return combos
        return combos.sources.keys.filter { it.action == MouseComboAction.SWITCH_POINTER }.fold(combos) { acting, combo -> acting.without(combo) }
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

    /** What the combos have changed for each player, against where their layout starts. */
    fun status(players: List<PlayerState>): MouseModeStatus {
        val moved = players.filter { player -> canToggle(player) && chosen[player.player]?.let { it != startsOn(player) } == true }
        val (on, off) = moved.partition { chosen[it.player] == true }
        val repointed = players.filter(::hasHeldPointer).filter { player ->
            val setup = setupOf(player) ?: return@filter false
            switched[player.player]?.let { it != player.pointerOptions.resolve(setup.held) } == true
        }
        return MouseModeStatus(
            on = on.mapTo(mutableSetOf()) { it.player },
            off = off.mapTo(mutableSetOf()) { it.player },
            pointers = repointed.associate { it.player to heldPointerOf(it) },
        )
    }

    // A held pointer takes the pad, so in a game it waits for the combo; the desk alone takes nothing.
    private fun startsOn(player: PlayerState) = console.value == Console.PC || !hasHeldPointer(player)

    private companion object {
        val VERTICAL_ROWS = listOf(MouseAction.SCROLL_UP, MouseAction.SCROLL_DOWN)
        val HORIZONTAL_ROWS = listOf(MouseAction.SCROLL_LEFT, MouseAction.SCROLL_RIGHT)
        val SCROLL_ROWS = VERTICAL_ROWS + HORIZONTAL_ROWS
    }
}
