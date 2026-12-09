package com.joegec.joycon2android.connection

import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.MouseSensor
import com.joegec.joycon2android.model.Side
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PacketParserTest {

    // A minimal but valid input report: left stick at 0x0A, right stick at 0x0D, and the Pro
    // Controller's back-paddle byte at 0x07 (GR = bit 0, GL = bit 1).
    private fun packet(
        leftStick: Pair<Int, Int> = 0x123 to 0x456,
        rightStick: Pair<Int, Int> = 0x789 to 0xABC,
        paddleByte: Int = 0,
        buttons: Int = 0,
    ): ByteArray = ByteArray(64).apply {
        putButtons(buttons)
        putStick(0x0A, leftStick)
        putStick(0x0D, rightStick)
        this[0x07] = paddleByte.toByte()
    }

    private fun ByteArray.putButtons(buttons: Int) {
        for (i in 0 until 4) this[0x03 + i] = ((buttons shr (8 * i)) and 0xFF).toByte()
    }

    private fun ByteArray.putStick(offset: Int, stick: Pair<Int, Int>) {
        val (x, y) = stick
        val v = (x and 0xFFF) or ((y and 0xFFF) shl 12)
        this[offset] = (v and 0xFF).toByte()
        this[offset + 1] = ((v shr 8) and 0xFF).toByte()
        this[offset + 2] = ((v shr 16) and 0xFF).toByte()
    }

    @Test
    fun `rejects packets below the minimum size`() {
        assertNull(PacketParser.parse(ByteArray(16), Side.PRO))
    }

    @Test
    fun `pro decodes both sticks from their own offsets`() {
        val input = PacketParser.parse(packet(), Side.PRO)!!
        assertEquals(0x123, input.stickX)
        assertEquals(0x456, input.stickY)
        assertEquals(0x789, input.rightStickX)
        assertEquals(0xABC, input.rightStickY)
    }

    @Test
    fun `a single left joy-con reports no right stick`() {
        val input = PacketParser.parse(packet(), Side.LEFT)!!
        assertEquals(0x123, input.stickX)
        assertEquals(2048, input.rightStickX)
        assertEquals(2048, input.rightStickY)
    }

    @Test
    fun `a left joy-con drops the right half's buttons a clone mirrors into its report`() {
        val input = PacketParser.parse(packet(buttons = 0x01000100), Side.LEFT)!! // Down | Y
        assertEquals(setOf(JoyconButton.Down.id), input.pressed)
        assertEquals(0x01000000L, input.buttons)
    }

    @Test
    fun `a right joy-con drops the left half's buttons a clone mirrors into its report`() {
        val input = PacketParser.parse(packet(buttons = 0x40104000), Side.RIGHT)!! // L | Home | R
        assertEquals(setOf(JoyconButton.Home.id, JoyconButton.R.id), input.pressed)
    }

    @Test
    fun `a pro controller keeps both halves' buttons`() {
        val input = PacketParser.parse(packet(buttons = 0x01000100), Side.PRO)!!
        assertEquals(setOf(JoyconButton.Down.id, JoyconButton.Y.id), input.pressed)
    }

    @Test
    fun `back paddles decode from byte 0x07`() {
        val input = PacketParser.parse(packet(paddleByte = 0x03), Side.PRO)!!
        assertTrue(JoyconButton.GR.id in input.pressed)
        assertTrue(JoyconButton.GL.id in input.pressed)
    }

    @Test
    fun `paddles are absent when their bits are clear`() {
        val input = PacketParser.parse(packet(paddleByte = 0x00), Side.PRO)!!
        assertTrue(JoyconButton.GR.id !in input.pressed)
        assertTrue(JoyconButton.GL.id !in input.pressed)
    }

    @Test
    fun `analog triggers decode raw from bytes 0x3C and 0x3D`() {
        val data = ByteArray(63).apply {
            this[0x3C] = 0xEA.toByte()
            this[0x3D] = 0x22
        }
        val input = PacketParser.parse(data, Side.PRO)!!
        assertEquals(0xEA, input.triggerLeft)
        assertEquals(0x22, input.triggerRight)
    }

    @Test
    fun `triggers read zero from a packet too short to carry them`() {
        val input = PacketParser.parse(ByteArray(0x3C), Side.PRO)!!
        assertEquals(0, input.triggerLeft)
        assertEquals(0, input.triggerRight)
    }

    @Test
    fun `a joy-con decodes its mouse counters and distance as int16`() {
        val data = ByteArray(63).apply {
            this[0x10] = 0x34; this[0x11] = 0x12       // X 0x1234
            this[0x12] = 0xFE.toByte(); this[0x13] = 0xFF.toByte() // Y -2
            this[0x16] = 0x96.toByte(); this[0x17] = 0x00 // distance 150
        }

        assertEquals(MouseSensor(x = 0x1234, y = -2, distance = 150), PacketParser.parse(data, Side.RIGHT)!!.mouse)
    }

    @Test
    fun `a pro controller has no mouse`() {
        assertNull(PacketParser.parse(ByteArray(63), Side.PRO)!!.mouse)
    }

    @Test
    fun `known button bits cover the buttons and back paddles and nothing past them`() {
        assertEquals(0x03_FF7F_FF00L, PacketParser.knownButtonBits)
    }
}
