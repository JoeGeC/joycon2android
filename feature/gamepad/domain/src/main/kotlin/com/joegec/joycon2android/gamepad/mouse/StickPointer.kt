package com.joegec.joycon2android.gamepad.mouse

import kotlin.math.hypot

/** One stick as a mouse: docs/virtual-gamepad.md#stick-pointer */
class StickPointer(private val nowMs: () -> Long) {

    private var lastMs: Long? = null
    private var restX = 0f
    private var restY = 0f
    private val wheel = StickWheel()

    /** [stickX] and [stickY] as the player holds the controller; [scrolling] turns the wheel instead. */
    fun read(stickX: Int, stickY: Int, speedPercent: Int, scrolling: Boolean): MouseFrame {
        val elapsedMs = elapsedMs()
        val x = stickTilt(stickX)
        val y = stickTilt(stickY)
        if (scrolling) {
            forgetRest()
            return MouseFrame(wheel = wheel.read(y, elapsedMs))
        }
        wheel.reset()
        val lean = hypot(x, y)
        if (lean < DEAD_ZONE) {
            forgetRest()
            return MouseFrame()
        }
        val step = countsPerSecond(lean, speedPercent) * elapsedMs / 1000f / lean
        restX += x * step
        restY -= y * step
        val dx = restX.toInt()
        val dy = restY.toInt()
        restX -= dx
        restY -= dy
        return MouseFrame(dx = dx, dy = dy)
    }

    private fun countsPerSecond(lean: Float, speedPercent: Int): Float {
        val past = ((lean - DEAD_ZONE) / (1f - DEAD_ZONE)).coerceAtMost(1f)
        return past * past * MAX_COUNTS_PER_SECOND * speedPercent / 100f
    }

    private fun forgetRest() {
        restX = 0f
        restY = 0f
    }

    private fun elapsedMs(): Int {
        val now = nowMs()
        val last = lastMs
        lastMs = now
        return if (last == null) 0 else (now - last).coerceIn(0L, MAX_ELAPSED_MS).toInt()
    }

    private companion object {
        const val DEAD_ZONE = 0.15f
        const val MAX_COUNTS_PER_SECOND = 2000f
        const val MAX_ELAPSED_MS = 100L
    }
}
