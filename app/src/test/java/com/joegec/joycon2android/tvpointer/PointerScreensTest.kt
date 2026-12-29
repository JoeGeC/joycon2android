package com.joegec.joycon2android.tvpointer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PointerScreensTest {

    @Test
    fun `reads our mouse's display, not another mouse's`() {
        assertEquals(17, parse(mouseOn = 17, tvShows = 17).on)
    }

    @Test
    fun `a TV with an app counts as having content`() {
        assertEquals(setOf(0, 4, 17), parse(mouseOn = 0, tvShows = 17).withContent)
    }

    @Test
    fun `a mirroring TV reports the top screen's display`() {
        assertEquals(setOf(0, 4), parse(mouseOn = 0, tvShows = 0).withContent)
    }

    @Test
    fun `no mouse, no display`() {
        assertNull(PointerScreens.parse("  Device 11: ODIN Station Virtual Mouse\n      DisplayId: 0", MOUSE).on)
    }

    private fun parse(mouseOn: Int, tvShows: Int) = PointerScreens.parse(pointerDump(mouseOn, tvShows), MOUSE)
}
