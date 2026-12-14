package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.ConnectedJoycon
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.MotionSupport
import com.joegec.joycon2android.model.MouseSensor
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import com.joegec.joycon2android.model.Side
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

    @Test
    fun `a Joy-Con 2 points on the desk, with its stick or with motion`() {
        val joycon2 = PlayerState(PlayerNumber.P1, right = ConnectedJoycon("r", Side.RIGHT, "R", input = JoyconInput(mouse = MouseSensor(0, 0, 3100))))

        assertEquals(PointerControl.entries.toSet(), joycon2.pointerControls)
    }

    @Test
    fun `a controller without a gyroscope or the desk sensor points only with its stick`() {
        val pro = PlayerState(PlayerNumber.P1, left = ConnectedJoycon("p", Side.PRO, "Pro", input = JoyconInput(motionSupport = MotionSupport.None)))

        assertEquals(setOf(PointerControl.STICK), pro.pointerControls)
    }

    @Test
    fun `a pair points with the right Joy-Con's gyroscope`() {
        val pair = PlayerState(
            PlayerNumber.P1,
            left = ConnectedJoycon("l", Side.LEFT, "L"),
            right = ConnectedJoycon("r", Side.RIGHT, "R", input = JoyconInput(motionSupport = MotionSupport.None)),
        )

        assertTrue(PointerControl.MOTION !in pair.pointerControls)
    }

    @Test
    fun `a choice the controller can't make falls back to the stick`() {
        assertEquals(PointerControl.STICK, setOf(PointerControl.STICK).resolve(PointerControl.MOTION))
        assertEquals(PointerControl.MOTION, PointerControl.entries.toSet().resolve(PointerControl.MOTION))
    }
}
