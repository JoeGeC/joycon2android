package com.joegec.joycon2android.connection

import android.os.SystemClock

/** Reading the summary: docs/protocol.md#link-quality */
internal class LinkStats(
    private val windowMs: Long = 5_000,
    private val clock: () -> Long = SystemClock::elapsedRealtime,
    private val log: (String) -> Unit,
) {
    private var windowStart = NONE
    private var lastArrival = NONE
    private var lastControllerMs = 0
    private var reports = 0
    private var longestWait = 0L
    private var longestControllerGap = 0
    private var bunched = 0

    fun onReport(controllerMs: Int) {
        val now = clock()
        if (lastArrival == NONE) {
            windowStart = now
        } else {
            record(now - lastArrival, (controllerMs - lastControllerMs) and CONTROLLER_CLOCK_MASK)
        }
        lastArrival = now
        lastControllerMs = controllerMs
        reports++
        if (now - windowStart >= windowMs) {
            log(summary())
            startWindow(now)
        }
    }

    private fun record(waitMs: Long, controllerGapMs: Int) {
        longestWait = maxOf(longestWait, waitMs)
        longestControllerGap = maxOf(longestControllerGap, controllerGapMs)
        if (waitMs < BUNCHED_MS) bunched++
    }

    private fun summary() =
        "Link: $reports reports in $windowMs ms, longest wait $longestWait ms, " +
            "longest gap on the controller's clock $longestControllerGap ms, $bunched bunched"

    private fun startWindow(now: Long) {
        windowStart = now
        reports = 0
        longestWait = 0
        longestControllerGap = 0
        bunched = 0
    }

    private companion object {
        const val NONE = -1L
        const val BUNCHED_MS = 3L
        const val CONTROLLER_CLOCK_MASK = 0xFFFFFF
    }
}
