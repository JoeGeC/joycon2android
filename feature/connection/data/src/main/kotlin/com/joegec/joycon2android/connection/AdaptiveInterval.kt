package com.joegec.joycon2android.connection

/** 7.5 ms while the link keeps up, 15 ms while it can't: docs/protocol.md#falling-behind */
internal class AdaptiveInterval(
    private val scheduler: OpScheduler,
    private val clock: () -> Long,
    private val requestFastest: () -> Unit,
    private val requestFast: () -> Unit,
    private val log: (String) -> Unit,
) {
    private val backlog = LinkBacklog()
    private val retry = Runnable { retryFastest() }
    private var enabled = false
    private var backedOff = false
    private var retryDelayMs = FIRST_RETRY_MS
    private var fastestSince = 0L

    @Synchronized
    fun setEnabled(on: Boolean) {
        val wasEnabled = enabled
        enabled = on
        when {
            !on -> stop()
            backedOff -> requestFast()
            wasEnabled -> requestFastest()
            else -> startFastest()
        }
    }

    @Synchronized
    fun onReport(controllerMs: Int) {
        val lateForMs = backlog.onReport(clock(), controllerMs)
        if (enabled && !backedOff && lateForMs >= FALLEN_BEHIND_MS) backOff(lateForMs)
    }

    private fun backOff(lateForMs: Long) {
        if (clock() - fastestSince >= STEADY_MS) retryDelayMs = FIRST_RETRY_MS
        backedOff = true
        requestFast()
        log("Reports late for $lateForMs ms at 7.5 ms; using 15 ms, retrying in ${retryDelayMs / 1_000} s")
        scheduler.postDelayed(retry, retryDelayMs)
        retryDelayMs = minOf(retryDelayMs * 2, MAX_RETRY_MS)
    }

    @Synchronized
    private fun retryFastest() {
        if (!enabled || !backedOff) return
        backedOff = false
        log("Retrying 7.5 ms")
        startFastest()
    }

    private fun startFastest() {
        fastestSince = clock()
        requestFastest()
    }

    private fun stop() {
        scheduler.cancel(retry)
        backedOff = false
        retryDelayMs = FIRST_RETRY_MS
    }

    private companion object {
        const val FALLEN_BEHIND_MS = 500L
        const val FIRST_RETRY_MS = 30_000L
        const val MAX_RETRY_MS = 480_000L
        const val STEADY_MS = 300_000L
    }
}
