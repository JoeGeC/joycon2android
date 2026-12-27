package com.joegec.joycon2android.connection

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PacketCounterDetectorTest {

    private val detector = PacketCounterDetector()

    @Test
    fun `eight single steps are a counter`() {
        (0..7).forEach(detector::onReport)
        assertFalse(detector.isCounter)

        detector.onReport(8)
        assertTrue(detector.isCounter)
    }

    @Test
    fun `a counter is spotted across its wrap`() {
        (0..8).forEach { detector.onReport((0xFC + it) and 0xFF) }

        assertTrue(detector.isCounter)
    }

    @Test
    fun `a millisecond clock is not a counter`() {
        (0..1_000).forEach { detector.onReport(it * 7) }

        assertFalse(detector.isCounter)
    }

    @Test
    fun `a longer step starts the count again`() {
        (0..7).forEach(detector::onReport)
        (15..22).forEach(detector::onReport)

        assertFalse(detector.isCounter)
    }
}
