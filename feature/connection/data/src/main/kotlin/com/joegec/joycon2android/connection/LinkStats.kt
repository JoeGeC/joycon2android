package com.joegec.joycon2android.connection

import android.os.SystemClock

/** Reading the summary: docs/protocol.md#link-quality */
internal class LinkStats(
    windowMs: Long = 5_000,
    private val clock: () -> Long = SystemClock::elapsedRealtime,
    private val log: (String) -> Unit,
) {
    private val arrivals = ArrivalWindow(windowMs)
    private val counterDetector = PacketCounterDetector()
    private var lastPacketId = NO_REPORT
    private var longestControllerGap = 0
    private var lost = 0

    fun onReport(packetId: Int) {
        counterDetector.onReport(packetId)
        if (lastPacketId != NO_REPORT) recordGap(lastPacketId, packetId)
        lastPacketId = packetId
        if (arrivals.onArrival(clock())) {
            log("Link: ${arrivals.describe()}, ${describeGaps()}")
            arrivals.restart()
            longestControllerGap = 0
            lost = 0
        }
    }

    private fun recordGap(from: Int, to: Int) {
        longestControllerGap = maxOf(longestControllerGap, (to - from) and PacketParser.PACKET_ID_MASK)
        lost += (PacketCounterDetector.counterSteps(from, to) - 1).coerceAtLeast(0)
    }

    private fun describeGaps(): String =
        if (counterDetector.isCounter) "$lost lost by the counter"
        else "longest gap on the controller's clock $longestControllerGap ms"

    private companion object {
        const val NO_REPORT = -1
    }
}
