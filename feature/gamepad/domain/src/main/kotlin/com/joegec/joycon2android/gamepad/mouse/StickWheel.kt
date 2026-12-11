package com.joegec.joycon2android.gamepad.mouse

import kotlin.math.abs

/** A stick's tilt as wheel detents, turning faster the further it leans. */
class StickWheel {

    private var detents = 0f

    fun read(tilt: Float, elapsedMs: Int): Int {
        if (abs(tilt) < DEAD_ZONE) {
            reset()
            return 0
        }
        detents += tilt * DETENTS_PER_SECOND * elapsedMs / 1000f
        val whole = detents.toInt()
        detents -= whole
        return whole
    }

    fun reset() {
        detents = 0f
    }

    private companion object {
        const val DEAD_ZONE = 0.25f
        const val DETENTS_PER_SECOND = 20f
    }
}
