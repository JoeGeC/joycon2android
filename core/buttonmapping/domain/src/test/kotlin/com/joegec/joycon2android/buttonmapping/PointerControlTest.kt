package com.joegec.joycon2android.buttonmapping

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PointerControlTest {

    @Test
    fun `unset or unknown, the desk moves the pointer`() {
        assertEquals(PointerControl.DESK, emptyMap<String, String>().pointerControl)
        assertEquals(PointerControl.DESK, mapOf(POINTER_CONTROL_KEY to "GYRO").pointerControl)
    }

    @Test
    fun `stored, the stick moves it`() {
        assertEquals(PointerControl.STICK, mapOf(POINTER_CONTROL_KEY to pointerControlEntry(PointerControl.STICK)).pointerControl)
    }

    @Test
    fun `the desk is stored empty, so the body keeps matching its layout`() {
        assertEquals("", pointerControlEntry(PointerControl.DESK))
    }

    @Test
    fun `pointer speed reads its default, clamps to its range, and stores the default empty`() {
        assertEquals(DEFAULT_POINTER_SPEED_PERCENT, emptyMap<String, String>().pointerSpeedPercent)
        assertEquals(POINTER_SPEED_RANGE.last, mapOf(POINTER_SPEED_KEY to "400").pointerSpeedPercent)
        assertEquals("", pointerSpeedEntry(DEFAULT_POINTER_SPEED_PERCENT))
        assertEquals("80", pointerSpeedEntry(80))
    }

    @Test
    fun `a grip switch keeps how the pointer moves`() {
        assertTrue(POINTER_CONTROL_KEY in DEVICE_KEY_TARGETS)
        assertTrue(POINTER_SPEED_KEY in DEVICE_KEY_TARGETS)
        assertTrue(POINTER_STICK_KEY in DEVICE_KEY_TARGETS)
    }

    @Test
    fun `the pointer stick survives the legacy whole-stick expansion`() {
        val stored = mapOf(POINTER_STICK_KEY to pointerStickEntry(StickSource.RIGHT_STICK))

        assertEquals(StickSource.RIGHT_STICK, stored.withLegacyStickRoutesExpanded().pointerStickChoice)
    }

    @Test
    fun `unset, the left stick points`() {
        assertEquals(StickSource.LEFT_STICK, emptyMap<String, String>().pointerStickChoice)
    }
}
