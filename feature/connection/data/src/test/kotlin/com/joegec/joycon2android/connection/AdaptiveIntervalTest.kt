package com.joegec.joycon2android.connection

import org.junit.Assert.assertEquals
import org.junit.Test

class AdaptiveIntervalTest {

    private val scheduler = ManualScheduler()
    private val requests = mutableListOf<String>()
    private val interval = AdaptiveInterval(
        scheduler = scheduler,
        clock = { scheduler.nowMs },
        requestFastest = { requests += FASTEST },
        requestFast = { requests += FAST },
        log = {},
    )
    private var controllerMs = 0

    @Test
    fun `enabling asks for the fastest interval`() {
        interval.setEnabled(true)

        assertEquals(listOf(FASTEST), requests)
    }

    @Test
    fun `a link that keeps up stays at the fastest interval`() {
        interval.setEnabled(true)
        keepUp(8_000)

        assertEquals(listOf(FASTEST), requests)
    }

    @Test
    fun `falling behind backs off to the fast interval`() {
        interval.setEnabled(true)
        onTimeReport()
        stall(600)

        assertEquals(listOf(FASTEST, FAST), requests)
    }

    @Test
    fun `a short stall does not back off`() {
        interval.setEnabled(true)
        onTimeReport()
        stall(300)

        assertEquals(listOf(FASTEST), requests)
    }

    @Test
    fun `falling behind while disabled asks for nothing`() {
        onTimeReport()
        stall(600)

        assertEquals(emptyList<String>(), requests)
    }

    @Test
    fun `the fastest interval is retried after 30 s`() {
        interval.setEnabled(true)
        onTimeReport()
        stall(600)
        keepUp(29_992)
        assertEquals(listOf(FASTEST, FAST), requests)

        keepUp(8)
        assertEquals(listOf(FASTEST, FAST, FASTEST), requests)
    }

    @Test
    fun `falling behind again soon after a retry doubles the wait`() {
        interval.setEnabled(true)
        onTimeReport()
        stall(600)
        keepUp(30_000)
        stall(600)
        keepUp(30_000)
        assertEquals(listOf(FASTEST, FAST, FASTEST, FAST), requests)

        keepUp(30_000)
        assertEquals(listOf(FASTEST, FAST, FASTEST, FAST, FASTEST), requests)
    }

    @Test
    fun `five steady minutes resets the wait`() {
        interval.setEnabled(true)
        onTimeReport()
        stall(600)
        keepUp(30_000)
        keepUp(300_000)
        stall(600)
        keepUp(30_000)

        assertEquals(listOf(FASTEST, FAST, FASTEST, FAST, FASTEST), requests)
    }

    @Test
    fun `asking again while backed off keeps the fast interval`() {
        interval.setEnabled(true)
        onTimeReport()
        stall(600)
        interval.setEnabled(true)

        assertEquals(listOf(FASTEST, FAST, FAST), requests)
    }

    @Test
    fun `disabling cancels the retry`() {
        interval.setEnabled(true)
        onTimeReport()
        stall(600)
        interval.setEnabled(false)
        keepUp(30_000)

        assertEquals(listOf(FASTEST, FAST), requests)
    }

    @Test
    fun `an 8-bit counter never backs off`() {
        interval.setEnabled(true)
        repeat(2_000) { i ->
            scheduler.advanceBy(REPORT_MS.toLong())
            interval.onReport(i and 0xFF)
        }

        assertEquals(listOf(FASTEST), requests)
    }

    private fun onTimeReport() {
        scheduler.advanceBy(REPORT_MS.toLong())
        controllerMs += REPORT_MS
        interval.onReport(controllerMs)
    }

    private fun keepUp(ms: Long) = repeat((ms / REPORT_MS).toInt()) { onTimeReport() }

    private fun stall(ms: Long) {
        scheduler.advanceBy(ms)
        repeat((ms / REPORT_MS).toInt()) {
            controllerMs += REPORT_MS
            interval.onReport(controllerMs)
        }
    }

    private companion object {
        const val FASTEST = "7.5 ms"
        const val FAST = "15 ms"
        const val REPORT_MS = 8
    }
}
