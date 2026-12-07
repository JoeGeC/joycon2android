package com.joegec.joycon2android.connection

import android.os.SystemClock

/** Reading the summary: docs/protocol.md#link-quality */
internal class LinkStats(
    windowMs: Long = 5_000,
    private val clock: () -> Long = SystemClock::elapsedRealtime,
    private val log: (String) -> Unit,
) {
    private val arrivals = ArrivalWindow(windowMs)
    private var lastControllerMs = NO_REPORT
    private var longestControllerGap = 0

    fun onReport(controllerMs: Int) {
        if (lastControllerMs != NO_REPORT) {
            val gap = (controllerMs - lastControllerMs) and PacketParser.PACKET_ID_MASK
            longestControllerGap = maxOf(longestControllerGap, gap)
        }
        lastControllerMs = controllerMs
        if (arrivals.onArrival(clock())) {
            log("Link: ${arrivals.describe()}, longest gap on the controller's clock $longestControllerGap ms")
            arrivals.restart()
            longestControllerGap = 0
        }
    }

    private companion object {
        const val NO_REPORT = -1
    }
}
