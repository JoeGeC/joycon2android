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

class PointerOptionsTest {

    private val joycon2 = PlayerState(PlayerNumber.P1, right = ConnectedJoycon("r", Side.RIGHT, "R", input = JoyconInput(mouse = MouseSensor(0, 0, 3100))))
    private val pro = PlayerState(PlayerNumber.P1, left = ConnectedJoycon("p", Side.PRO, "Pro", input = JoyconInput(motionSupport = MotionSupport.None)))

    @Test
    fun `unset or unknown, the held pointer reads as unset`() {
        assertEquals(null, emptyMap<String, String>().heldPointer)
        assertEquals(null, mapOf(HELD_POINTER_KEY to "DESK").heldPointer)
    }

    @Test
    fun `unset, a controller that points on the desk holds no pointer, and one that can't holds the stick`() {
        assertEquals(HeldPointer.OFF, joycon2.pointerOptions.resolve(null))
        assertEquals(HeldPointer.STICK, pro.pointerOptions.resolve(null))
    }

    @Test
    fun `the choice unset reads as is stored empty, so the body keeps matching its layout`() {
        assertEquals("", joycon2.pointerOptions.entryFor(HeldPointer.OFF))
        assertEquals("STICK", joycon2.pointerOptions.entryFor(HeldPointer.STICK))
        assertEquals("", pro.pointerOptions.entryFor(HeldPointer.STICK))
        assertEquals("OFF", pro.pointerOptions.entryFor(HeldPointer.OFF))
    }

    @Test
    fun `the desk mouse is on unless stored off`() {
        assertTrue(emptyMap<String, String>().deskMouse)
        assertEquals(false, mapOf(DESK_MOUSE_KEY to deskMouseEntry(false)).deskMouse)
        assertEquals("", deskMouseEntry(true))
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
        assertTrue(HELD_POINTER_KEY in DEVICE_KEY_TARGETS)
        assertTrue(DESK_MOUSE_KEY in DEVICE_KEY_TARGETS)
        assertTrue(POINTER_SWITCH_KEY in DEVICE_KEY_TARGETS)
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
        assertEquals(PointerOptions.ALL, joycon2.pointerOptions)
    }

    @Test
    fun `a controller without a gyroscope or the desk sensor points only with its stick, or not at all`() {
        assertEquals(PointerOptions(desk = false, held = setOf(HeldPointer.OFF, HeldPointer.STICK)), pro.pointerOptions)
    }

    @Test
    fun `a pair points with the right Joy-Con's gyroscope`() {
        val pair = PlayerState(
            PlayerNumber.P1,
            left = ConnectedJoycon("l", Side.LEFT, "L"),
            right = ConnectedJoycon("r", Side.RIGHT, "R", input = JoyconInput(motionSupport = MotionSupport.None)),
        )

        assertTrue(HeldPointer.MOTION !in pair.pointerOptions.held)
    }

    @Test
    fun `a choice the controller can't make falls back to the stick`() {
        assertEquals(HeldPointer.STICK, pro.pointerOptions.resolve(HeldPointer.MOTION))
        assertEquals(HeldPointer.MOTION, PointerOptions.ALL.resolve(HeldPointer.MOTION))
    }

    @Test
    fun `switch pointer reaches the other held pointer only when bound and both can point`() {
        val motion = mapOf(HELD_POINTER_KEY to "MOTION")
        val switching = motion + (POINTER_SWITCH_KEY to "Chat")

        assertEquals(setOf(HeldPointer.MOTION), PointerOptions.ALL.reachable(motion))
        assertEquals(setOf(HeldPointer.STICK, HeldPointer.MOTION), PointerOptions.ALL.reachable(switching))
        assertEquals(setOf(HeldPointer.STICK), pro.pointerOptions.reachable(switching))
        assertEquals(emptySet<HeldPointer>(), PointerOptions.ALL.reachable(emptyMap()))
    }
}
