package com.joegec.joycon2android.connection.console

import android.os.SystemClock
import com.joegec.joycon2android.connection.ArrivalWindow

/** Reading the summary: docs/protocol.md#link-quality */
internal class ConsoleLinkStats(
    windowMs: Long = 5_000,
    private val clock: () -> Long = SystemClock::elapsedRealtime,
    private val log: (String) -> Unit,
) {
    private val arrivals = ArrivalWindow(windowMs)
    private var lastCounter = NO_REPORT
    private var lastMotionClock = NO_REPORT
    private var lost = 0
    private var motionAdvance = 0L

    fun onReport(counter: Int, motionClock: Int?) {
        if (lastCounter != NO_REPORT) lost += (((counter - lastCounter) and COUNTER_MASK) - 1).coerceAtLeast(0)
        lastCounter = counter
        trackMotionClock(motionClock)
        if (arrivals.onArrival(clock())) {
            log("Link: ${arrivals.describe()}, $lost lost by the counter, motion clock +$motionAdvance")
            arrivals.restart()
            lost = 0
            motionAdvance = 0
        }
    }

    private fun trackMotionClock(motionClock: Int?) {
        if (motionClock == null) return
        if (lastMotionClock != NO_REPORT) motionAdvance += (motionClock - lastMotionClock) and MOTION_CLOCK_MASK
        lastMotionClock = motionClock
    }

    private companion object {
        const val NO_REPORT = -1
        const val COUNTER_MASK = 0xFF
        const val MOTION_CLOCK_MASK = 0xFFFFFF
    }
}
