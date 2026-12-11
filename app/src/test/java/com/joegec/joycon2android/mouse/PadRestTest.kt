package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.androidkeys.RoutedOutputs
import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.JoyconMouseSetup
import com.joegec.joycon2android.buttonmapping.PointerControl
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

class PadRestTest {

    private val flipped = MutableStateFlow(emptySet<PlayerNumber>())
    private val console = MutableStateFlow(Console.SWITCH_PRO)
    private val rest = PadRest(
        MouseModes(
            MutableStateFlow(mapOf(PlayerNumber.P1 to JoyconMouseSetup(PointerControl.STICK))),
            console,
            flipped,
        ),
    )

    private val player = PlayerState(
        PlayerNumber.P1,
        left = ConnectedJoycon(
            "l",
            Side.LEFT,
            "L",
            input = JoyconInput(stickX = 4095, pressed = setOf(JoyconButton.Up.id)),
        ),
    )

    private fun route() =
        rest.route(AppUiState(players = listOf(player)), RoutedOutputs(listOf(GamepadFrame(player)), listOf(player)))

    @Test
    fun `with the stick mouse on in a game the pad rests`() {
        flipped.value = setOf(PlayerNumber.P1)

        val routed = route()

        assertEquals(emptySet<String>(), routed.gamepad.single().state.pressed)
        assertEquals(2048, routed.dsu.single().leftStickX)
    }

    @Test
    fun `with the stick mouse off the game keeps the pad`() {
        val routed = route()

        assertEquals(setOf(JoyconButton.Up.id), routed.gamepad.single().state.pressed)
    }

    @Test
    fun `in Mouse and keys the pad stays the player's`() {
        console.value = Console.PC

        val routed = route()

        assertEquals(setOf(JoyconButton.Up.id), routed.gamepad.single().state.pressed)
    }
}
