package com.joegec.joycon2android.connection

/** Logs a report's raw button bytes, before the parser keeps only the bits it knows: docs/protocol.md#buttons-uint32-at-0x03 */
internal class ButtonBytesLog(private val bytes: IntRange, private val log: (String) -> Unit) {

    private val name = "Buttons 0x%02X-0x%02X".format(bytes.first, bytes.last)
    private var last: List<Byte>? = null

    fun onReport(report: ByteArray) {
        if (report.size <= bytes.last) return
        val current = report.slice(bytes)
        if (current == last) return
        last = current
        log("$name: ${current.joinToString(" ") { "%02X".format(it) }}")
    }
}
