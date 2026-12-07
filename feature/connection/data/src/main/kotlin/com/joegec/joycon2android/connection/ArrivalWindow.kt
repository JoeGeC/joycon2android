package com.joegec.joycon2android.connection

/** Reading the summary: docs/protocol.md#link-quality */
internal class ArrivalWindow(private val windowMs: Long) {
    private var windowStart = NONE
    private var lastArrival = NONE
    private var reports = 0
    private var longestWait = 0L
    private var bunched = 0

    /** True when this arrival closes the window: read [describe], then [restart]. */
    fun onArrival(nowMs: Long): Boolean {
        if (lastArrival == NONE) windowStart = nowMs else record(nowMs - lastArrival)
        lastArrival = nowMs
        reports++
        return nowMs - windowStart >= windowMs
    }

    fun describe(): String =
        "$reports reports in ${lastArrival - windowStart} ms, longest wait $longestWait ms, $bunched bunched"

    fun restart() {
        windowStart = lastArrival
        reports = 0
        longestWait = 0
        bunched = 0
    }

    private fun record(waitMs: Long) {
        longestWait = maxOf(longestWait, waitMs)
        if (waitMs < BUNCHED_MS) bunched++
    }

    private companion object {
        const val NONE = -1L
        const val BUNCHED_MS = 3L
    }
}
