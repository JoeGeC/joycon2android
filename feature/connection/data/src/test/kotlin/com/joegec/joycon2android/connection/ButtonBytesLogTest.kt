package com.joegec.joycon2android.connection

import org.junit.Assert.assertEquals
import org.junit.Test

class ButtonBytesLogTest {

    private val logged = mutableListOf<String>()
    private val buttonLog = ButtonBytesLog(0x03..0x09) { logged += it }

    private fun report(vararg buttonBytes: Int, from: Int = 0x03) = ByteArray(64).apply {
        buttonBytes.forEachIndexed { i, b -> this[from + i] = b.toByte() }
    }

    @Test
    fun `logs the raw button bytes when they change`() {
        buttonLog.onReport(report())
        buttonLog.onReport(report(0x00, 0x20, 0x00, 0x20))

        assertEquals(
            listOf("Buttons 0x03-0x09: 00 00 00 00 00 00 00", "Buttons 0x03-0x09: 00 20 00 20 00 00 00"),
            logged,
        )
    }

    @Test
    fun `logs only the bytes in its range`() {
        val consoleLog = ButtonBytesLog(0x02..0x04) { logged += it }

        consoleLog.onReport(report(0x01, 0x22, 0x03, 0x44, from = 0x02))

        assertEquals(listOf("Buttons 0x02-0x04: 01 22 03"), logged)
    }

    @Test
    fun `stays quiet while the buttons hold still`() {
        buttonLog.onReport(report(0x01))
        buttonLog.onReport(report(0x01))

        assertEquals(1, logged.size)
    }

    @Test
    fun `ignores a report too short to hold the buttons`() {
        buttonLog.onReport(ByteArray(0x09))

        assertEquals(emptyList<String>(), logged)
    }
}
