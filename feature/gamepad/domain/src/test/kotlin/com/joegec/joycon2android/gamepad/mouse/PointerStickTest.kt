package com.joegec.joycon2android.gamepad.mouse

import com.joegec.joycon2android.buttonmapping.StickSource
import com.joegec.joycon2android.model.ConnectedJoycon
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import com.joegec.joycon2android.model.Side
import org.junit.Assert.assertEquals
import org.junit.Test

class PointerStickTest {

    private fun joycon(side: Side, x: Int = 2048, y: Int = 2048) =
        ConnectedJoycon(side.name, side, side.name, input = JoyconInput(stickX = x, stickY = y))

    private val pair = PlayerState(PlayerNumber.P1, left = joycon(Side.LEFT, x = 4095), right = joycon(Side.RIGHT, y = 0))

    @Test
    fun `a pair points with the stick chosen`() {
        assertEquals(StickSource.LEFT_STICK, pair.pointerStick(StickSource.LEFT_STICK))
        assertEquals(StickSource.RIGHT_STICK, pair.pointerStick(StickSource.RIGHT_STICK))
        assertEquals(4095 to 2048, pair.stickAsHeld(StickSource.LEFT_STICK))
        assertEquals(2048 to 0, pair.stickAsHeld(StickSource.RIGHT_STICK))
    }

    @Test
    fun `a lone Joy-Con points with its own stick whatever is chosen`() {
        assertEquals(StickSource.LEFT_STICK, PlayerState(PlayerNumber.P1, left = joycon(Side.LEFT)).pointerStick(StickSource.RIGHT_STICK))
        assertEquals(StickSource.RIGHT_STICK, PlayerState(PlayerNumber.P1, right = joycon(Side.RIGHT)).pointerStick(StickSource.LEFT_STICK))
    }

    @Test
    fun `a sideways Joy-Con's stick turns with it`() {
        // Hardware up on a sideways right Joy-Con is right as held.
        val sideways = PlayerState(PlayerNumber.P1, right = joycon(Side.RIGHT, y = 4095))

        assertEquals(4095 to 2048, sideways.stickAsHeld(StickSource.RIGHT_STICK))
    }

    @Test
    fun `an upright Joy-Con's stick stays as the hardware reads it`() {
        val upright = PlayerState(PlayerNumber.P1, right = joycon(Side.RIGHT, y = 4095), upright = true)

        assertEquals(2048 to 4095, upright.stickAsHeld(StickSource.RIGHT_STICK))
    }
}
