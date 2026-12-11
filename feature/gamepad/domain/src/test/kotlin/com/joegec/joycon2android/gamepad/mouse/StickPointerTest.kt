package com.joegec.joycon2android.gamepad.mouse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StickPointerTest {

    private var now = 0L
    private val pointer = StickPointer { now }

    private fun readAfter(millis: Long, x: Int, y: Int, speed: Int = 100, scrolling: Boolean = false): MouseFrame {
        now += millis
        return pointer.read(x, y, speed, scrolling)
    }

    private fun start(x: Int = CENTER, y: Int = CENTER) = pointer.read(x, y, 100, scrolling = false)

    @Test
    fun `the first reading moves nothing, as no time has passed`() {
        assertEquals(MouseFrame(), start(x = FULL_RIGHT))
    }

    @Test
    fun `full right for a tenth of a second moves 200 counts at full speed`() {
        start()

        assertEquals(MouseFrame(dx = 200), readAfter(100, FULL_RIGHT, CENTER))
    }

    @Test
    fun `half speed moves half as far`() {
        start()

        assertEquals(MouseFrame(dx = 100), readAfter(100, FULL_RIGHT, CENTER, speed = 50))
    }

    @Test
    fun `up on the stick moves the pointer up the screen`() {
        start()

        assertEquals(MouseFrame(dy = -200), readAfter(100, CENTER, FULL_UP))
    }

    @Test
    fun `inside the dead zone nothing moves`() {
        start()

        assertEquals(MouseFrame(), readAfter(100, CENTER + 250, CENTER))
    }

    @Test
    fun `a slight lean still moves, as fractions of a count carry over`() {
        start()
        val moved = (1..50).sumOf { readAfter(5, CENTER + 500, CENTER).dx }

        assertTrue("moved $moved", moved > 0)
    }

    @Test
    fun `a long gap between packets counts as a tenth of a second`() {
        start()

        assertEquals(MouseFrame(dx = 200), readAfter(5_000, FULL_RIGHT, CENTER))
    }

    @Test
    fun `scrolling turns the wheel and leaves the pointer still`() {
        start()

        assertEquals(MouseFrame(wheel = 2), readAfter(100, FULL_RIGHT, FULL_UP, scrolling = true))
    }

    private companion object {
        const val CENTER = 2048
        const val FULL_RIGHT = 4095
        const val FULL_UP = 4095
    }
}
