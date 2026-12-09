package com.joegec.joycon2android.gamepad

import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.JoyconSide
import com.joegec.joycon2android.buttonmapping.preset.MappingPresets
import com.joegec.joycon2android.model.ConnectedJoycon
import com.joegec.joycon2android.model.ControllerModel
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import com.joegec.joycon2android.model.Side
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnreadHomeTest {

    private val homeHeld = JoyconInput(pressed = setOf(JoyconButton.Home.id, JoyconButton.A.id))

    private val pair = PlayerState(
        PlayerNumber.P1,
        left = ConnectedJoycon("l", Side.LEFT, "L"),
        right = ConnectedJoycon("r", Side.RIGHT, "R", input = homeHeld),
    )
    private val pro = PlayerState(PlayerNumber.P1, left = ConnectedJoycon("p", Side.PRO, "Pro", input = homeHeld))
    private val gameCube = PlayerState(
        PlayerNumber.P1,
        left = ConnectedJoycon("g", Side.PRO, "GC", model = ControllerModel.GAMECUBE, input = homeHeld),
    )

    private fun defaultMapping(console: Console, side: JoyconSide) = MappingPresets.default(console).entries(side)

    private fun sent(unread: UnreadHome, state: PlayerState) = unread.withheldFrom(GamepadFrame(state)).gamepad.pressed

    @Test
    fun `a pair's GameCube mapping leaves Home unread`() {
        assertFalse(UnreadHome.readsHome(Console.GAMECUBE, defaultMapping(Console.GAMECUBE, JoyconSide.DUAL), JoyconSide.DUAL))
    }

    @Test
    fun `a sideways right Joy-Con's GameCube Z reads Home`() {
        assertTrue(UnreadHome.readsHome(Console.GAMECUBE, defaultMapping(Console.GAMECUBE, JoyconSide.RIGHT), JoyconSide.RIGHT))
    }

    @Test
    fun `a pair's Wii mapping reads Home`() {
        assertTrue(UnreadHome.readsHome(Console.WIIMOTE_NUNCHUK, defaultMapping(Console.WIIMOTE_NUNCHUK, JoyconSide.DUAL), JoyconSide.DUAL))
    }

    @Test
    fun `an unread Home is held back from the pad and the rest still sent`() {
        val unread = UnreadHome(Console.GAMECUBE, setOf(PlayerNumber.P1))

        assertEquals(setOf(JoyconButton.A.id), sent(unread, pair))
    }

    @Test
    fun `a player whose Home is read keeps it`() {
        val unread = UnreadHome(Console.GAMECUBE, setOf(PlayerNumber.P2))

        assertTrue(JoyconButton.Home.id in sent(unread, pair))
    }

    @Test
    fun `a Pro Controller keeps Home, as its Dolphin section is the player's own`() {
        val unread = UnreadHome(Console.GAMECUBE, setOf(PlayerNumber.P1))

        assertTrue(JoyconButton.Home.id in sent(unread, pro))
    }

    @Test
    fun `a GameCube controller on GameCube is set up by the app, so its unread Home is held back`() {
        val unread = UnreadHome(Console.GAMECUBE, setOf(PlayerNumber.P1))

        assertFalse(JoyconButton.Home.id in sent(unread, gameCube))
    }
}
