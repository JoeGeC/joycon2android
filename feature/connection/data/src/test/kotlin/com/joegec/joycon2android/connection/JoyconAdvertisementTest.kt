package com.joegec.joycon2android.connection

import com.joegec.joycon2android.model.ControllerModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JoyconAdvertisementTest {

    // Captured from a right Joy-Con 2: SYNC held (pairing) vs A pressed (wake)
    private val pairing = bytes("01 00 03 7E 05 66 20 00 01 00 00 00 00 00 00 00 0F 00 00 00 00 00 00 00")
    // NSO GameCube controller, SYNC held (Retroid Pocket Nova capture, 2026-10-07)
    private val gameCube = bytes("01 00 03 7E 05 73 20 00 01 00 00 00 00 00 00 00 0F 00 00 00 00 00 00 00")
    private val wake = bytes("01 00 03 7E 05 66 20 00 01 00 09 A7 9A 55 E2 98 0F 00 00 00 00 00 00 00")

    @Test
    fun `pairing-mode advertisement has a zeroed host MAC`() {
        assertTrue(JoyconAdvertisement.isPairing(pairing))
    }

    @Test
    fun `button-press wake advertisement carries the bonded host MAC`() {
        assertFalse(JoyconAdvertisement.isPairing(wake))
    }

    @Test
    fun `short or unknown layouts are not blocked`() {
        assertTrue(JoyconAdvertisement.isPairing(ByteArray(4)))
    }

    @Test
    fun `the product ID names the model`() {
        assertEquals(ControllerModel.JOYCON_RIGHT, JoyconAdvertisement.model(pairing))
        assertEquals(ControllerModel.GAMECUBE, JoyconAdvertisement.model(gameCube))
    }

    @Test
    fun `Mobapad M12 Pro halves keep their advertised sides despite Pro in the name`() {
        val left = bytes("01 00 03 7E 05 67 20")
        val right = bytes("01 00 03 7E 05 66 20")

        assertEquals(ControllerModel.JOYCON_LEFT, JoyconAdvertisement.model(left, "Mobapad-M12-Pro-L"))
        assertEquals(ControllerModel.JOYCON_RIGHT, JoyconAdvertisement.model(right, "Mobapad-M12-Pro-R"))
    }

    @Test
    fun `a Pro Controller is recognised by its own product ID`() {
        assertEquals(ControllerModel.PRO_CONTROLLER, JoyconAdvertisement.model(bytes("01 00 03 7E 05 69 20")))
    }

    @Test
    fun `the name is a fallback for unknown or missing product IDs`() {
        val unknown = bytes("01 00 03 7E 05 66 21")
        val truncated = bytes("01 00 03 7E 05 67")

        assertEquals(ControllerModel.JOYCON_LEFT, JoyconAdvertisement.model(unknown, "Joy-Con (L)"))
        assertEquals(ControllerModel.JOYCON_RIGHT, JoyconAdvertisement.model(truncated, "Right Joy-Con"))
        assertEquals(ControllerModel.PRO_CONTROLLER, JoyconAdvertisement.model(ByteArray(4), "Pro Controller"))
    }

    @Test
    fun `an unknown product ID or short data names no model`() {
        assertNull(JoyconAdvertisement.model(bytes("01 00 03 7E 05 99 20")))
        assertNull(JoyconAdvertisement.model(ByteArray(4)))
    }

    private fun bytes(hex: String): ByteArray =
        hex.split(" ").map { it.toInt(16).toByte() }.toByteArray()
}
