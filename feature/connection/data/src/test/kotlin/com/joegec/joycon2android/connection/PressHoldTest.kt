package com.joegec.joycon2android.connection

import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.JoyconInput
import org.junit.Assert.assertEquals
import org.junit.Test

class PressHoldTest {

    private val scheduler = ManualScheduler()
    private val published = mutableListOf<JoyconInput>()
    private val hold = PressHold(minPressMs = 34, scheduler = scheduler, clock = { scheduler.nowMs }) { published += it }

    private val a = 0x00000800L // BUTTON_A
    private val b = 0x00000400L // BUTTON_B

    @Test
    fun `a press released in the same burst stays published until the minimum has passed`() {
        hold.onReport(report(a))
        hold.onReport(report(0))

        assertEquals(setOf(JoyconButton.A.id), published.last().pressed)
        scheduler.advanceBy(33)
        assertEquals(setOf(JoyconButton.A.id), published.last().pressed)
        scheduler.advanceBy(1)
        assertEquals(emptySet<String>(), published.last().pressed)
    }

    @Test
    fun `a press longer than the minimum is released with its report`() {
        hold.onReport(report(a))
        scheduler.advanceBy(50)
        hold.onReport(report(0))

        assertEquals(0L, published.last().buttons)
    }

    @Test
    fun `a held press is kept alongside the buttons of the latest report`() {
        hold.onReport(report(a))
        hold.onReport(report(b))

        assertEquals(setOf(JoyconButton.A.id, JoyconButton.B.id), published.last().pressed)
        scheduler.advanceBy(34)
        assertEquals(setOf(JoyconButton.B.id), published.last().pressed)
    }

    @Test
    fun `reset drops a pending release`() {
        hold.onReport(report(a))
        hold.onReport(report(0))
        hold.reset()
        val count = published.size
        scheduler.advanceBy(34)

        assertEquals(count, published.size)
    }

    private fun report(buttons: Long) = JoyconInput(buttons = buttons, pressed = PacketParser.decodeButtons(buttons))
}
