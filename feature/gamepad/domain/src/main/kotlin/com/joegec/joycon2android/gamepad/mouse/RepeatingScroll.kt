package com.joegec.joycon2android.gamepad.mouse

/** One wheel axis held as a key: a detent on press, then one every [repeatMs] while held. */
class RepeatingScroll(private val nowMs: () -> Long, private val repeatMs: Long = 100L) {

    private var scrolling = 0
    private var nextDetentAtMs = 0L

    /** [direction] is +1, -1 or 0. */
    fun detent(direction: Int): Int {
        val now = nowMs()
        val detent = when {
            direction == 0 -> 0
            direction != scrolling -> direction.also { nextDetentAtMs = now + repeatMs }
            now >= nextDetentAtMs -> direction.also { nextDetentAtMs += repeatMs }
            else -> 0
        }
        scrolling = direction
        return detent
    }
}
