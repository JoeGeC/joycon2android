package com.joegec.joycon2android.connection

import com.joegec.joycon2android.model.BatteryCharge
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.MouseSensor
import com.joegec.joycon2android.model.Side
import java.nio.ByteBuffer
import java.nio.ByteOrder

object PacketParser {

    // The packet id is the controller's millisecond clock: docs/protocol.md#packet-layout
    const val PACKET_ID_MASK = 0xFFFFFF

    private const val MIN_PACKET_SIZE = 0x3B
    private const val TRIGGER_LEFT = 0x3C
    private const val TRIGGER_RIGHT = 0x3D

    // docs/protocol.md#packet-layout. The back-paddle byte (0x07) is folded into bits 32..39.
    private val buttonMasks: List<Pair<Long, JoyconButton>> = listOf(
        0x80000000L to JoyconButton.ZL, 0x40000000L to JoyconButton.L, 0x00010000L to JoyconButton.Minus,
        0x00080000L to JoyconButton.LS, 0x01000000L to JoyconButton.Down, 0x02000000L to JoyconButton.Up,
        0x04000000L to JoyconButton.Right, 0x08000000L to JoyconButton.Left, 0x00200000L to JoyconButton.Capture,
        0x10000000L to JoyconButton.SrLeft, 0x20000000L to JoyconButton.SlLeft, 0x00100000L to JoyconButton.Home,
        0x00400000L to JoyconButton.Chat, 0x00020000L to JoyconButton.Plus, 0x00001000L to JoyconButton.SrRight,
        0x00002000L to JoyconButton.SlRight, 0x00004000L to JoyconButton.R, 0x00008000L to JoyconButton.ZR,
        0x00040000L to JoyconButton.RS, 0x00000100L to JoyconButton.Y, 0x00000200L to JoyconButton.X,
        0x00000400L to JoyconButton.B, 0x00000800L to JoyconButton.A,
        0x0100000000L to JoyconButton.GR, 0x0200000000L to JoyconButton.GL,
    )

    /** Every bit [parse] decodes, counted from 0x03. */
    internal val knownButtonBits: Long = buttonMasks.fold(0L) { acc, (mask, _) -> acc or mask }

    private val leftJoyconMask = maskOf(JoyconButton.leftJoycon)
    private val rightJoyconMask = maskOf(JoyconButton.rightJoycon)

    fun parse(data: ByteArray, side: Side): JoyconInput? {
        if (data.size < MIN_PACKET_SIZE) return null
        val bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)

        val buttons = ownButtons(
            (bb.getInt(0x03).toLong() and 0xFFFFFFFFL) or ((data[0x07].toInt() and 0xFF).toLong() shl 32),
            side,
        )
        val (sx, sy) = resolveStick(data, side)
        val (rsx, rsy) = if (side == Side.PRO) decodeStick(data, 0x0D) else (2048 to 2048)

        return JoyconInput(
            packetId = decodeUint24(data, 0),
            buttons = buttons,
            pressed = decodeButtons(buttons),
            stickX = sx,
            stickY = sy,
            rightStickX = rsx,
            rightStickY = rsy,
            accelX = bb.getShort(0x30).toInt(),
            accelY = bb.getShort(0x32).toInt(),
            accelZ = bb.getShort(0x34).toInt(),
            gyroX = bb.getShort(0x36).toInt(),
            gyroY = bb.getShort(0x38).toInt(),
            gyroZ = bb.getShort(0x3A).toInt(),
            battery = BatteryCharge.fromVolts((bb.getShort(0x1F).toInt() and 0xFFFF) / 1000f),
            triggerLeft = uint8OrZero(data, TRIGGER_LEFT),
            triggerRight = uint8OrZero(data, TRIGGER_RIGHT),
            mouse = if (side == Side.LEFT || side == Side.RIGHT) decodeMouse(bb) else null,
        )
    }

    // docs/protocol.md#buttons-uint32-at-0x03: some clones set the other half's bits too.
    private fun ownButtons(buttons: Long, side: Side): Long = when (side) {
        Side.LEFT -> buttons and leftJoyconMask
        Side.RIGHT -> buttons and rightJoyconMask
        Side.PRO, Side.UNKNOWN -> buttons
    }

    private fun maskOf(buttons: Set<JoyconButton>): Long =
        buttonMasks.filter { (_, button) -> button in buttons }.fold(0L) { acc, (mask, _) -> acc or mask }

    private fun decodeMouse(bb: ByteBuffer) =
        MouseSensor(x = bb.getShort(0x10).toInt(), y = bb.getShort(0x12).toInt(), distance = bb.getShort(0x16).toInt())

    private fun resolveStick(data: ByteArray, side: Side): Pair<Int, Int> {
        if (side == Side.LEFT || side == Side.PRO) return decodeStick(data, 0x0A)
        if (side == Side.RIGHT) return decodeStick(data, 0x0D)

        // For UNKNOWN: check both offsets and use whichever has non-center data
        val left = decodeStick(data, 0x0A)
        val right = decodeStick(data, 0x0D)
        val leftActive = isStickActive(left)
        val rightActive = isStickActive(right)
        return when {
            leftActive && !rightActive -> left
            rightActive && !leftActive -> right
            leftActive -> left
            else -> left
        }
    }

    private fun isStickActive(stick: Pair<Int, Int>): Boolean {
        val (x, y) = stick
        return x != 0 || y != 0
    }

    /** 12-bit packed stick: 3 bytes → (x, y) each 0..4095 */
    private fun decodeStick(data: ByteArray, offset: Int): Pair<Int, Int> {
        val v = (data[offset].toInt() and 0xFF) or
            ((data[offset + 1].toInt() and 0xFF) shl 8) or
            ((data[offset + 2].toInt() and 0xFF) shl 16)
        return (v and 0xFFF) to ((v shr 12) and 0xFFF)
    }

    private fun uint8OrZero(data: ByteArray, offset: Int): Int =
        if (offset < data.size) data[offset].toInt() and 0xFF else 0

    private fun decodeUint24(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) or
            ((data[offset + 1].toInt() and 0xFF) shl 8) or
            ((data[offset + 2].toInt() and 0xFF) shl 16)

    internal fun decodeButtons(buttons: Long): Set<String> =
        buttonMasks.filter { (mask, _) -> buttons and mask != 0L }.map { it.second.id }.toSet()
}
