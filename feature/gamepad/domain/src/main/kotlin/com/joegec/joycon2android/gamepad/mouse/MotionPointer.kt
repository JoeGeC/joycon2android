package com.joegec.joycon2android.gamepad.mouse

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sqrt

/** Turns one controller's turning into pointer counts: docs/virtual-gamepad.md#motion-pointer */
class MotionPointer {

    private var lastArrivalMs: Long? = null
    private var sampleMs = NOMINAL_SAMPLE_MS
    private var restX = 0f
    private var restY = 0f
    private var wasClicking = false
    private var stillUntilMs = Long.MIN_VALUE

    /**
     * Call once per new sample, bias already removed; [arrivalMs] times the controller's report rate.
     * [clicking] while a click is held: pressing one holds the pointer still a moment, so it lands where aimed.
     */
    fun read(motion: PointerMotion, arrivalMs: Long, speedPercent: Int, paused: Boolean, clicking: Boolean = false): MouseFrame {
        timeSample(arrivalMs)
        if (clicking && !wasClicking) stillUntilMs = arrivalMs + CLICK_STILL_MS
        wasClicking = clicking
        if (paused || arrivalMs < stillUntilMs) {
            restX = 0f
            restY = 0f
            return MouseFrame()
        }
        val across = horizontal(motion)
        val upward = motion.pitch
        val speed = hypot(across, upward)
        val scale = tightening(speed) * acceleration(speed) * speedPercent / 100f * MAX_COUNTS_PER_DEGREE * sampleMs / 1000f
        restX += across * scale
        restY -= upward * scale
        val dx = restX.toInt()
        val dy = restY.toInt()
        restX -= dx
        restY -= dy
        return MouseFrame(dx = dx, dy = dy)
    }

    // Reports bunch up behind a late one, so one sample's share of time is the average gap, not its own.
    private fun timeSample(arrivalMs: Long) {
        val last = lastArrivalMs
        lastArrivalMs = arrivalMs
        if (last == null) return
        val gap = (arrivalMs - last).toFloat().coerceIn(0f, MAX_GAP_MS)
        sampleMs += (gap - sampleMs) * GAP_AVERAGING
    }

    /** Player space: turning about gravity, whichever way the controller is held. GyroWiki's player space gyro. */
    private fun horizontal(motion: PointerMotion): Float {
        val (x, y, z) = motion.up
        val length = sqrt(x * x + y * y + z * z)
        if (length == 0f) return -motion.yaw
        val worldYaw = (motion.yaw * y + motion.roll * z) / length
        val turn = hypot(motion.yaw, motion.roll)
        return -sign(worldYaw) * min(abs(worldYaw) * YAW_RELAX, turn)
    }

    // Below the threshold a hand's tremor is scaled away rather than cut off, so slow aiming still moves.
    private fun tightening(speed: Float) = (speed / TIGHTENING_DPS).coerceAtMost(1f)

    private fun acceleration(speed: Float) = 1f + (speed / FAST_DPS).coerceAtMost(1f) * (FAST_GAIN - 1f)

    private companion object {
        const val MAX_COUNTS_PER_DEGREE = 100f
        const val NOMINAL_SAMPLE_MS = 7.5f
        const val MAX_GAP_MS = 50f
        const val GAP_AVERAGING = 0.05f

        // JoyShockMapper's: ±60° about gravity still reads as turning.
        const val YAW_RELAX = 2f
        // JoyShockMapper's sample cursor config.
        const val TIGHTENING_DPS = 5f
        const val FAST_DPS = 75f
        const val FAST_GAIN = 2f

        // Covers a tap's release too, and restarts on a double-click's second press.
        const val CLICK_STILL_MS = 150L
    }
}
