package com.joegec.joycon2android.connection

/** How late reports arrive against the controller's clock: docs/protocol.md#falling-behind */
internal class LinkBacklog(
    private val lateMs: Long = 50,
    private val baselineWindowMs: Long = 5_000,
) {
    private val counterDetector = PacketCounterDetector()
    private var lastControllerMs = NO_REPORT
    private var controllerElapsed = 0L
    private var windowStart = 0L
    private var windowEarliest = Long.MAX_VALUE
    private var previousWindowEarliest = Long.MAX_VALUE
    private var lateSince: Long? = null

    /** How long, in ms, reports have arrived late; 0 while the link keeps up or the controller has no clock. */
    fun onReport(arrivalMs: Long, controllerMs: Int): Long {
        counterDetector.onReport(controllerMs)
        if (counterDetector.isCounter) return 0
        val offset = arrivalMs - advanceControllerClock(controllerMs)
        trackEarliest(arrivalMs, offset)
        val backlog = offset - minOf(windowEarliest, previousWindowEarliest)
        if (backlog < lateMs) {
            lateSince = null
            return 0
        }
        val since = lateSince ?: (arrivalMs - backlog).also { lateSince = it }
        return arrivalMs - since
    }

    private fun advanceControllerClock(controllerMs: Int): Long {
        if (lastControllerMs != NO_REPORT) {
            controllerElapsed += (controllerMs - lastControllerMs) and PacketParser.PACKET_ID_MASK
        }
        lastControllerMs = controllerMs
        return controllerElapsed
    }

    private fun trackEarliest(arrivalMs: Long, offset: Long) {
        if (arrivalMs - windowStart >= baselineWindowMs) {
            previousWindowEarliest = windowEarliest
            windowEarliest = Long.MAX_VALUE
            windowStart = arrivalMs
        }
        windowEarliest = minOf(windowEarliest, offset)
    }

    private companion object {
        const val NO_REPORT = -1
    }
}
