package com.joegec.joycon2android.connection

/** Logs a report's raw button bytes, before [PacketParser] keeps only the bits it knows: docs/protocol.md#buttons-uint32-at-0x03 */
internal class ButtonBytesLog(private val log: (String) -> Unit) {

    private var last: List<Byte>? = null

    fun onReport(report: ByteArray) {
        if (report.size < END) return
        val bytes = report.copyOfRange(START, END).toList()
        if (bytes == last) return
        last = bytes
        log("Buttons 0x03-0x09: ${bytes.joinToString(" ") { "%02X".format(it) }}")
    }

    private companion object {
        const val START = 0x03
        const val END = 0x0A // buttons, back paddles and the two bytes before the left stick
    }
}
