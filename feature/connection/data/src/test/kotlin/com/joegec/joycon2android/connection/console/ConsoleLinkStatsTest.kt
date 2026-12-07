package com.joegec.joycon2android.connection.console

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsoleLinkStatsTest {

    private var nowMs = 0L
    private val logged = mutableListOf<String>()
    private val stats = ConsoleLinkStats(windowMs = 100, clock = { nowMs }) { logged += it }

    @Test
    fun `summarises arrivals, lost reports and the motion clock once a window`() {
        arrive(atMs = 0, counter = 10, motionClock = 1_000)
        arrive(atMs = 5, counter = 11, motionClock = 1_005)
        arrive(atMs = 60, counter = 14, motionClock = 1_020) // two lost
        arrive(atMs = 61, counter = 15, motionClock = 1_025) // bunched
        arrive(atMs = 100, counter = 16, motionClock = 1_030)

        assertEquals(
            listOf("Link: 5 reports in 100 ms, longest wait 55 ms, 1 bunched, 2 lost by the counter, motion clock +30"),
            logged,
        )
    }

    @Test
    fun `the counter wrapping loses nothing`() {
        arrive(atMs = 0, counter = 255, motionClock = null)
        arrive(atMs = 100, counter = 0, motionClock = null)

        assertTrue(logged.single().contains(", 0 lost"))
    }

    @Test
    fun `the motion clock wrapping is a short advance`() {
        arrive(atMs = 0, counter = 1, motionClock = 0xFFFFFE)
        arrive(atMs = 100, counter = 2, motionClock = 3)

        assertTrue(logged.single().endsWith("motion clock +5"))
    }

    @Test
    fun `reports without a motion clock leave it unchanged`() {
        arrive(atMs = 0, counter = 1, motionClock = 1_000)
        arrive(atMs = 50, counter = 2, motionClock = null)
        arrive(atMs = 100, counter = 3, motionClock = 1_010)

        assertTrue(logged.single().endsWith("motion clock +10"))
    }

    @Test
    fun `the next window starts from the closing report`() {
        arrive(atMs = 0, counter = 1, motionClock = 1_000)
        arrive(atMs = 100, counter = 2, motionClock = 1_010)
        arrive(atMs = 200, counter = 3, motionClock = 1_030)

        assertEquals(
            "Link: 1 reports in 100 ms, longest wait 100 ms, 0 bunched, 0 lost by the counter, motion clock +20",
            logged.last(),
        )
    }

    private fun arrive(atMs: Long, counter: Int, motionClock: Int?) {
        nowMs = atMs
        stats.onReport(counter, motionClock)
    }
}
