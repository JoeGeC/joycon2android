package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.ConnectedJoycon
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import com.joegec.joycon2android.model.Side
import org.junit.Assert.assertEquals
import org.junit.Test

class PressedSourceTest {

    private fun pair(pressed: Set<String> = emptySet(), leftStickY: Int = 2048, rightStickX: Int = 2048) = PlayerState(
        PlayerNumber.P1,
        left = ConnectedJoycon("l", Side.LEFT, "L", input = JoyconInput(pressed = pressed, stickY = leftStickY)),
        right = ConnectedJoycon("r", Side.RIGHT, "R", input = JoyconInput(stickX = rightStickX)),
    )

    private fun loneLeft(stickY: Int) = PlayerState(
        PlayerNumber.P1,
        left = ConnectedJoycon("l", Side.LEFT, "L", input = JoyconInput(stickY = stickY)),
    )

    private fun PlayerState.held(side: JoyconSide = JoyconSide.DUAL, heldSideways: Boolean = false) = heldSources(side, heldSideways)

    @Test
    fun `every button down is held`() {
        assertEquals(
            setOf(MappingSource.Button(JoyconButton.ZL), MappingSource.Button(JoyconButton.L)),
            pair(setOf("ZL", "L")).held(),
        )
    }

    @Test
    fun `a stick counts once it leans past half-way`() {
        assertEquals(emptySet<MappingSource>(), pair(leftStickY = 2048 + 900).held())
        assertEquals(
            setOf(MappingSource.Stick(StickSource.LEFT_STICK, StickDirection.UP)),
            pair(leftStickY = 2048 + 1200).held(),
        )
    }

    @Test
    fun `a stick pushed diagonally counts only the way it leans furthest`() {
        val diagonal = PlayerState(
            PlayerNumber.P1,
            left = ConnectedJoycon("l", Side.LEFT, "L", input = JoyconInput(stickX = 2048 + 1300, stickY = 2048 + 1500)),
        )

        assertEquals(setOf(MappingSource.Stick(StickSource.LEFT_STICK, StickDirection.UP)), diagonal.held(JoyconSide.LEFT))
    }

    @Test
    fun `each stick counts on its own`() {
        assertEquals(
            setOf(
                MappingSource.Stick(StickSource.LEFT_STICK, StickDirection.UP),
                MappingSource.Stick(StickSource.RIGHT_STICK, StickDirection.LEFT),
            ),
            pair(leftStickY = 4000, rightStickX = 0).held(),
        )
    }

    @Test
    fun `a sideways Joy-Con's stick comes back in the frame its mapping is stored in`() {
        assertEquals(
            setOf(MappingSource.Stick(StickSource.LEFT_STICK, StickDirection.LEFT)),
            loneLeft(stickY = 4000).held(JoyconSide.LEFT, heldSideways = true),
        )
    }

    @Test
    fun `an upright Joy-Con's stick stays in the hardware's frame`() {
        assertEquals(
            setOf(MappingSource.Stick(StickSource.LEFT_STICK, StickDirection.UP)),
            loneLeft(stickY = 4000).held(JoyconSide.LEFT),
        )
    }
}
