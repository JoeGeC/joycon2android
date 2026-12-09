package com.joegec.joycon2android.connection

import org.junit.Assert.assertEquals
import org.junit.Test

class UnknownButtonBitsLogTest {

    private val logged = mutableListOf<String>()
    private val buttonLog = UnknownButtonBitsLog(0x03..0x05, knownBits = 0x0001_00FFL) { logged += it }

    private fun report(vararg buttonBytes: Int, from: Int = 0x03) = ByteArray(64).apply {
        buttonBytes.forEachIndexed { i, b -> this[from + i] = b.toByte() }
    }

    @Test
    fun `logs the unknown bits when they change`() {
        buttonLog.onReport(report())
        buttonLog.onReport(report(0x00, 0x20, 0x02))

        assertEquals(
            listOf("Unknown button bits 0x03-0x05: 00 00 00", "Unknown button bits 0x03-0x05: 00 20 02"),
            logged,
        )
    }

    @Test
    fun `stays quiet while only known buttons change`() {
        buttonLog.onReport(report())
        buttonLog.onReport(report(0xFF, 0x00, 0x01))

        assertEquals(1, logged.size)
    }

    @Test
    fun `masks the known bits out of the line`() {
        buttonLog.onReport(report(0xFF, 0x40, 0x03))

        assertEquals(listOf("Unknown button bits 0x03-0x05: 00 40 02"), logged)
    }

    @Test
    fun `logs only the bytes in its range`() {
        val consoleLog = UnknownButtonBitsLog(0x02..0x04, knownBits = 0L) { logged += it }

        consoleLog.onReport(report(0x01, 0x22, 0x03, 0x44, from = 0x02))

        assertEquals(listOf("Unknown button bits 0x02-0x04: 01 22 03"), logged)
    }

    @Test
    fun `stays quiet while the unknown bits hold still`() {
        buttonLog.onReport(report(0x00, 0x01))
        buttonLog.onReport(report(0x00, 0x01))

        assertEquals(1, logged.size)
    }

    @Test
    fun `ignores a report too short to hold the buttons`() {
        buttonLog.onReport(ByteArray(0x05))

        assertEquals(emptyList<String>(), logged)
    }
}
