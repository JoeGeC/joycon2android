package com.joegec.joycon2android.tvpointer

import com.joegec.joycon2android.gamepad.mouse.MouseFrame
import com.joegec.joycon2android.gamepad.mouse.MouseRepository
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** A mouse that reports being used, at once and then at most every [REPORT_GAP_MS]. */
class PointingMouse(
    private val mouse: MouseRepository,
    private val nowMs: () -> Long,
) : MouseRepository by mouse {

    private val _pointing = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val pointing: SharedFlow<Unit> = _pointing.asSharedFlow()

    @Volatile
    private var reportedAtMs: Long? = null

    override fun push(frame: MouseFrame) {
        mouse.push(frame)
        if (frame.moves || frame.buttons.isNotEmpty()) report()
    }

    private fun report() {
        val now = nowMs()
        if (reportedAtMs?.let { now - it < REPORT_GAP_MS } == true) return
        reportedAtMs = now
        _pointing.tryEmit(Unit)
    }

    companion object {
        const val REPORT_GAP_MS = 3_000L
    }
}
