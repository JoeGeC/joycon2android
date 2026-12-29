package com.joegec.joycon2android.frames

import com.joegec.joycon2android.androidkeys.RoutedOutputs
import com.joegec.joycon2android.buttonmapping.JoyconSide
import com.joegec.joycon2android.buttonmapping.PlayerBody
import com.joegec.joycon2android.gamepad.GamepadFrame
import com.joegec.joycon2android.model.AppUiState
import com.joegec.joycon2android.model.ConnectedJoycon
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import com.joegec.joycon2android.model.Side
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionFramesTest {

    private val player = PlayerState(
        PlayerNumber.P1,
        right = ConnectedJoycon("r", Side.RIGHT, "R", input = JoyconInput(pressed = setOf(JoyconButton.A.id, JoyconButton.B.id))),
    )
    private val state = AppUiState(players = listOf(player, PlayerState(PlayerNumber.P2)))
    private val activePlayers = ActivePlayers()
    private val gamepad = mutableListOf<List<GamepadFrame>>()
    private val dsu = mutableListOf<List<PlayerState>>()

    // Device keys leave only B; the game's mapping adds X.
    private val frames = SessionFrames(
        activePlayers = activePlayers,
        markUpright = { it },
        resolveChords = { it },
        routeDeviceKeys = { s ->
            val taken = s.activePlayers.map { it.copy(right = it.right!!.copy(input = JoyconInput(pressed = setOf(JoyconButton.B.id)))) }
            RoutedOutputs(taken.map(::GamepadFrame), taken)
        },
        forGame = { it.copy(state = it.state.withPressed(it.state.pressed + JoyconButton.X.id)) },
        forDsu = { it.withPressed(it.pressed + JoyconButton.X.id) },
        pushGamepad = { gamepad += it },
        pushDsu = { dsu += it },
    )

    @Test
    fun `the game's mapping shapes what the device keys leave, for the pad and DSU`() {
        frames.onState(state)

        val expected = setOf(JoyconButton.B.id, JoyconButton.X.id)
        assertEquals(expected, gamepad.single().single().state.pressed)
        assertEquals(expected, dsu.single().single().pressed)
    }

    @Test
    fun `the active players are those with a controller`() {
        frames.onState(state)

        assertEquals(listOf(PlayerNumber.P1), activePlayers.players.map { it.player })
        assertEquals(listOf(PlayerBody(PlayerNumber.P1, JoyconSide.RIGHT)), activePlayers.bodies.value)
        assertEquals(true, activePlayers.any.value)
    }
}
