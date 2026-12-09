package com.joegec.joycon2android.connection

/**
 * Logs the button bits a parser does not decode, so a controller's extra buttons show up in a problem
 * report without every known press filling it. [knownBits] holds bit `8 * i + n` for bit n of the range's byte i.
 */
internal class UnknownButtonBitsLog(
    private val bytes: IntRange,
    private val knownBits: Long,
    private val log: (String) -> Unit,
) {

    private val name = "Unknown button bits 0x%02X-0x%02X".format(bytes.first, bytes.last)
    private var last: List<Int>? = null

    fun onReport(report: ByteArray) {
        if (report.size <= bytes.last) return
        val unknown = bytes.mapIndexed { i, offset -> report[offset].toInt() and 0xFF and unknownMask(i) }
        if (unknown == last) return
        last = unknown
        log("$name: ${unknown.joinToString(" ") { "%02X".format(it) }}")
    }

    private fun unknownMask(byte: Int) = (knownBits shr (8 * byte)).toInt().inv() and 0xFF
}
