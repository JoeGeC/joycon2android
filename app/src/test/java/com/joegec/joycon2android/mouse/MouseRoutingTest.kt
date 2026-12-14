package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.androidkeys.RoutedOutputs
import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.HoldCombo
import com.joegec.joycon2android.buttonmapping.JoyconMouseSetup
import com.joegec.joycon2android.buttonmapping.KeyBindings
import com.joegec.joycon2android.buttonmapping.MappingSource
import com.joegec.joycon2android.buttonmapping.PointerControl
import com.joegec.joycon2android.gamepad.GamepadFrame
import com.joegec.joycon2android.gamepad.mouse.MouseFrame
import com.joegec.joycon2android.model.AppUiState
import com.joegec.joycon2android.model.ConnectedJoycon
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import com.joegec.joycon2android.model.Side
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Test

class MouseRoutingTest {

    private val combo = HoldCombo(listOf(MappingSource.Button(JoyconButton.Chat)), holdMillis = 1_000)
    private var now = 0L
    private val confirmed = mutableListOf<PlayerNumber>()
    private val pushed = mutableListOf<MouseFrame>()
    private val routing = MouseRouting(
        setups = MutableStateFlow(mapOf(PlayerNumber.P1 to JoyconMouseSetup(PointerControl.STICK))),
        console = MutableStateFlow(Console.SWITCH_PRO),
        acting = MutableStateFlow(true),
        actionBindings = MutableStateFlow(emptyMap()),
        comboBindings = MutableStateFlow(mapOf(PlayerNumber.P1 to KeyBindings(mapOf(combo to combo.sources)))),
        enabled = MutableStateFlow(true),
        nowMs = { now },
        confirmPress = { confirmed += it.player },
        push = { pushed += it },
    )

    private fun player(vararg pressed: JoyconButton) = PlayerState(
        PlayerNumber.P1,
        right = ConnectedJoycon("r", Side.RIGHT, "R", input = JoyconInput(pressed = pressed.map { it.id }.toSet())),
    )

    private fun pressedAt(millis: Long, player: PlayerState): Set<String> {
        now = millis
        return routing.route(
            AppUiState(players = listOf(player)),
            RoutedOutputs(listOf(GamepadFrame(player)), listOf(player)),
        ).gamepad.single().state.pressed
    }

    @Test
    fun `while the combo is held only the other buttons reach the game`() {
        assertEquals(setOf(JoyconButton.A.id), pressedAt(0, player(JoyconButton.Chat, JoyconButton.A)))
    }

    @Test
    fun `the frame the combo switches a stick mouse on the pad rests`() {
        pressedAt(0, player(JoyconButton.Chat, JoyconButton.A))

        assertEquals(emptySet<String>(), pressedAt(combo.holdMillis, player(JoyconButton.Chat, JoyconButton.A)))
        assertEquals(listOf(PlayerNumber.P1), confirmed)
        assertEquals(setOf(PlayerNumber.P1), routing.status.value.on)
    }

    @Test
    fun `every frame sends one mouse report`() {
        pressedAt(0, player())
        pressedAt(1, player())

        assertEquals(2, pushed.size)
    }
}
