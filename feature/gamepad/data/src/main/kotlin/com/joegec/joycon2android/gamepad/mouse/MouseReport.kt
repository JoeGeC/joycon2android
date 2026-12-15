package com.joegec.joycon2android.gamepad.mouse

/** Laid out by [MouseDescriptor]: buttons, X and Y as int16, then the wheel and pan as int8. */
object MouseReport {

    private const val SIZE = 7

    private val BUTTON_BITS = mapOf(MouseButton.PRIMARY to 0, MouseButton.SECONDARY to 1, MouseButton.MIDDLE to 2)

    fun build(frame: MouseFrame): ByteArray {
        val report = ByteArray(SIZE)
        report[0] = frame.buttons.fold(0) { acc, button -> acc or (1 shl BUTTON_BITS.getValue(button)) }.toByte()
        putInt16LE(report, 1, frame.dx.coerceIn(-Short.MAX_VALUE.toInt(), Short.MAX_VALUE.toInt()))
        putInt16LE(report, 3, frame.dy.coerceIn(-Short.MAX_VALUE.toInt(), Short.MAX_VALUE.toInt()))
        report[5] = frame.wheel.toInt8()
        report[6] = frame.pan.toInt8()
        return report
    }

    private fun Int.toInt8(): Byte = coerceIn(-Byte.MAX_VALUE.toInt(), Byte.MAX_VALUE.toInt()).toByte()

    private fun putInt16LE(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = (value and 0xFF).toByte()
        buf[offset + 1] = ((value shr 8) and 0xFF).toByte()
    }
}
