package com.joegec.joycon2android.gamepad.mouse

import com.joegec.joycon2android.model.ConnectedJoycon
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.MouseSensor
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import com.joegec.joycon2android.model.Side
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MouseSurfaceTest {

    private val onDesk = JoyconInput(accelX = 4096, mouse = MouseSensor(0, 0, 150))
    private val held = JoyconInput(accelX = 0, mouse = MouseSensor(0, 0, 150))

    private fun right(input: JoyconInput) = ConnectedJoycon("right", Side.RIGHT, "R", input = input)

    private fun left(input: JoyconInput) = ConnectedJoycon("left", Side.LEFT, "L", input = input)

    @Test
    fun `a Joy-Con in the hands isn't on the desk`() {
        assertFalse(PlayerState(PlayerNumber.P1, right = right(held)).restsOnDesk)
    }

    @Test
    fun `a Joy-Con standing on a surface is on the desk`() {
        assertTrue(PlayerState(PlayerNumber.P1, right = right(onDesk)).restsOnDesk)
    }

    @Test
    fun `one of a pair on a surface puts the pair on the desk`() {
        val pair = PlayerState(PlayerNumber.P1, left = left(held), right = right(onDesk))

        assertTrue(pair.restsOnDesk)
    }

    @Test
    fun `a controller with no sensor is never on the desk`() {
        val pro = ConnectedJoycon("pro", Side.PRO, "Pro", input = JoyconInput())

        assertFalse(PlayerState(PlayerNumber.P1, left = pro).restsOnDesk)
    }
}
