package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.androidkeys.RoutedOutputs
import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.HeldPointer
import com.joegec.joycon2android.buttonmapping.HoldCombo
import com.joegec.joycon2android.buttonmapping.JoyconMouseSetup
import com.joegec.joycon2android.buttonmapping.KeyBindings
import com.joegec.joycon2android.buttonmapping.MappingSource
import com.joegec.joycon2android.buttonmapping.MouseCombo
import com.joegec.joycon2android.buttonmapping.MouseComboAction
import com.joegec.joycon2android.gamepad.GamepadFrame
import com.joegec.joycon2android.gamepad.mouse.MouseFrame
import com.joegec.joycon2android.model.AppUiState
import com.joegec.joycon2android.model.ConnectedJoycon
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.MouseAction
import com.joegec.joycon2android.model.MouseSensor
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
        setups = MutableStateFlow(mapOf(PlayerNumber.P1 to JoyconMouseSetup(HeldPointer.STICK))),
        console = MutableStateFlow(Console.SWITCH_PRO),
        resting = MutableStateFlow(emptySet()),
        acting = MutableStateFlow(true),
        actionBindings = MutableStateFlow(emptyMap()),
        comboBindings = MutableStateFlow(mapOf(PlayerNumber.P1 to KeyBindings(mapOf(MouseCombo(MouseComboAction.TOGGLE, combo) to combo.sources)))),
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
    fun `with hands off, a game keeps the click buttons until a Joy-Con is on the desk`() {
        val click = MappingSource.Button(JoyconButton.R)
        val deskOnly = MouseRouting(
            setups = MutableStateFlow(mapOf(PlayerNumber.P1 to JoyconMouseSetup())),
            console = MutableStateFlow(Console.SWITCH_PRO),
            resting = MutableStateFlow(emptySet()),
            acting = MutableStateFlow(true),
            actionBindings = MutableStateFlow(mapOf(PlayerNumber.P1 to KeyBindings(mapOf(MouseAction.LEFT_CLICK to listOf(click))))),
            comboBindings = MutableStateFlow(mapOf(PlayerNumber.P1 to KeyBindings(mapOf(MouseCombo(MouseComboAction.TOGGLE, combo) to combo.sources)))),
            enabled = MutableStateFlow(true),
            nowMs = { now },
            confirmPress = { confirmed += it.player },
            push = { pushed += it },
        )
        fun pressed(input: JoyconInput): Set<String> {
            val joycon2 = PlayerState(PlayerNumber.P1, right = ConnectedJoycon("r", Side.RIGHT, "R", input = input))
            return deskOnly.route(AppUiState(players = listOf(joycon2)), RoutedOutputs(listOf(GamepadFrame(joycon2)), listOf(joycon2)))
                .gamepad.single().state.pressed
        }
        val buttons = setOf(JoyconButton.R.id)

        assertEquals(buttons, pressed(JoyconInput(pressed = buttons, mouse = MouseSensor(0, 0, 3100))))
        assertEquals(emptySet<String>(), pressed(JoyconInput(pressed = buttons, accelX = 4096, mouse = MouseSensor(0, 0, 150))))
    }

    @Test
    fun `every frame sends one mouse report`() {
        pressedAt(0, player())
        pressedAt(1, player())

        assertEquals(2, pushed.size)
    }
}
