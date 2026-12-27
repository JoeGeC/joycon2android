package com.joegec.joycon2android.connection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkStatsTest {

    private var nowMs = 0L
    private val logged = mutableListOf<String>()
    private val stats = LinkStats(windowMs = 100, clock = { nowMs }) { logged += it }

    @Test
    fun `summarises waits, controller gaps and bunched reports once a window`() {
        arrive(atMs = 0, controllerMs = 1_000)
        arrive(atMs = 15, controllerMs = 1_015)
        arrive(atMs = 75, controllerMs = 1_030) // late
        arrive(atMs = 76, controllerMs = 1_045) // bunched behind it
        arrive(atMs = 100, controllerMs = 1_100) // 55 ms lost on the controller's clock

        assertEquals(
            listOf("Link: 5 reports in 100 ms, longest wait 60 ms, 1 bunched, longest gap on the controller's clock 55 ms"),
            logged,
        )
    }

    @Test
    fun `the controller's clock wrapping is not a gap`() {
        arrive(atMs = 0, controllerMs = 0xFFFFF8)
        arrive(atMs = 100, controllerMs = 0x000007)

        assertTrue(logged.single().contains("controller's clock 15 ms"))
    }

    @Test
    fun `an 8-bit counter reports what it skipped instead of a clock gap`() {
        (0..9).forEach { i -> arrive(atMs = i * 7L, controllerMs = (0xFA + i) and 0xFF) }
        arrive(atMs = 100, controllerMs = 0x06) // two lost

        assertEquals(
            listOf("Link: 11 reports in 100 ms, longest wait 37 ms, 0 bunched, 2 lost by the counter"),
            logged,
        )
    }

    private fun arrive(atMs: Long, controllerMs: Int) {
        nowMs = atMs
        stats.onReport(controllerMs)
    }
}
