package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.androidkeys.OutputBindings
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

class MouseComboHoldbackTest {

    private val combo = HoldCombo(listOf(MappingSource.Button(JoyconButton.Chat)))
    private val modes = MouseModes(
        MutableStateFlow(mapOf(PlayerNumber.P1 to JoyconMouseSetup(HeldPointer.STICK))),
        MutableStateFlow(Console.SWITCH_PRO),
    )
    private val holdback = MouseComboHoldback(
        OutputBindings(
            MutableStateFlow(true),
            MutableStateFlow(mapOf(PlayerNumber.P1 to KeyBindings(mapOf(MouseCombo(MouseComboAction.TOGGLE, combo) to combo.sources)))),
        ),
        modes,
    )

    private fun player(vararg pressed: JoyconButton) = PlayerState(
        PlayerNumber.P1,
        right = ConnectedJoycon("r", Side.RIGHT, "R", input = JoyconInput(pressed = pressed.map { it.id }.toSet())),
    )

    private fun pressedAfter(player: PlayerState): Set<String> = holdback.route(
        AppUiState(players = listOf(player)),
        RoutedOutputs(listOf(GamepadFrame(player)), listOf(player)),
    ).gamepad.single().state.pressed

    @Test
    fun `a held combo never reaches the game`() {
        assertEquals(setOf(JoyconButton.A.id), pressedAfter(player(JoyconButton.Chat, JoyconButton.A)))
    }

    @Test
    fun `a combo let go before it toggles reaches the game as a tap`() {
        pressedAfter(player(JoyconButton.Chat))

        assertEquals(setOf(JoyconButton.Chat.id), pressedAfter(player()))
        assertEquals(emptySet<String>(), pressedAfter(player()))
    }

    @Test
    fun `a combo that toggled the mouse is never replayed`() {
        pressedAfter(player(JoyconButton.Chat))
        modes.switch(player())

        assertEquals(emptySet<String>(), pressedAfter(player()))
    }
}
