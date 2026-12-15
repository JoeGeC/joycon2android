package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.JoyconMouseSetup
import com.joegec.joycon2android.buttonmapping.KeyBindings
import com.joegec.joycon2android.buttonmapping.MappingSource
import com.joegec.joycon2android.buttonmapping.PointerControl
import com.joegec.joycon2android.buttonmapping.StickDirection
import com.joegec.joycon2android.buttonmapping.StickSource
import com.joegec.joycon2android.gamepad.mouse.ScrollAxes
import com.joegec.joycon2android.model.ConnectedJoycon
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.MouseAction
import com.joegec.joycon2android.model.MouseSensor
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import com.joegec.joycon2android.model.Side
import kotlinx.coroutines.flow.MutableStateFlow
import com.joegec.joycon2android.model.MotionSupport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MouseModesTest {

    private val setups = MutableStateFlow(mapOf(PlayerNumber.P1 to JoyconMouseSetup()))
    private val console = MutableStateFlow(Console.SWITCH_PRO)
    private val modes = MouseModes(setups, console)

    private val joycon2 = PlayerState(
        PlayerNumber.P1,
        right = ConnectedJoycon("r", Side.RIGHT, "R", input = JoyconInput(mouse = MouseSensor(0, 0, 3100))),
    )
    private val pro = PlayerState(PlayerNumber.P1, left = ConnectedJoycon("pro", Side.PRO, "Pro"))

    private fun stick() {
        setups.value = mapOf(PlayerNumber.P1 to JoyconMouseSetup(PointerControl.STICK))
    }

    @Test
    fun `the desk starts on`() {
        assertTrue(modes.movesOnDesk(joycon2))
        assertFalse(modes.pointsWithStick(joycon2))
    }

    @Test
    fun `the stick starts off in a game, so the game keeps it`() {
        stick()

        assertFalse(modes.isOn(joycon2))
    }

    @Test
    fun `the stick starts on in Mouse & keys`() {
        stick()
        console.value = Console.PC

        assertTrue(modes.pointsWithStick(joycon2))
    }

    @Test
    fun `the combo flips the mouse from where it starts`() {
        stick()
        modes.switch(joycon2)

        assertTrue(modes.pointsWithStick(joycon2))
        assertEquals(MouseModeStatus(on = setOf(PlayerNumber.P1)), modes.status(listOf(joycon2)))
    }

    @Test
    fun `a mouse switched on stays on when Stick changes to Desk`() {
        stick()
        modes.switch(joycon2)

        setups.value = mapOf(PlayerNumber.P1 to JoyconMouseSetup(PointerControl.DESK))

        assertTrue(modes.movesOnDesk(joycon2))
        assertEquals(MouseModeStatus(), modes.status(listOf(joycon2)))
    }

    @Test
    fun `a mouse switched off stays off when Desk changes to Stick in Mouse & keys`() {
        console.value = Console.PC
        modes.switch(joycon2)

        stick()

        assertFalse(modes.isOn(joycon2))
    }

    @Test
    fun `a player who leaves starts where their choice does when they're back`() {
        stick()
        modes.switch(joycon2)

        modes.keepOnly(emptyList())

        assertFalse(modes.isOn(joycon2))
    }

    @Test
    fun `a controller without the desk sensor points with its stick`() {
        assertEquals(PointerControl.STICK, modes.setupOf(pro)?.control)
        assertFalse(modes.isOn(pro))
    }

    @Test
    fun `a player not using the mouse has no setup and no mouse`() {
        setups.value = emptyMap()

        assertEquals(null, modes.setupOf(joycon2))
        assertFalse(modes.isOn(joycon2))
    }

    @Test
    fun `a desk mouse switched off shows as off`() {
        modes.switch(joycon2)

        assertEquals(MouseModeStatus(off = setOf(PlayerNumber.P1)), modes.status(listOf(joycon2)))
    }

    @Test
    fun `in Stick mode the pointer stick's bindings drop out, and on the desk hold to scroll does`() {
        val scrollUp = MappingSource.Stick(StickSource.RIGHT_STICK, StickDirection.UP)
        val zl = MappingSource.Button(JoyconButton.ZL)
        val bindings = KeyBindings(mapOf(MouseAction.SCROLL_UP to listOf(scrollUp), MouseAction.SCROLL_HOLD to listOf(zl)))

        assertEquals(mapOf(MouseAction.SCROLL_UP to listOf(scrollUp)), modes.actingBindings(joycon2, bindings).sources)
        stick()
        modes.switch(joycon2)
        assertEquals(mapOf(MouseAction.SCROLL_HOLD to listOf(zl)), modes.actingBindings(joycon2, bindings).sources)
    }

    private val zl = MappingSource.Button(JoyconButton.ZL)
    private val rightUp = MappingSource.Stick(StickSource.RIGHT_STICK, StickDirection.UP)
    private val leftUp = MappingSource.Stick(StickSource.LEFT_STICK, StickDirection.UP)
    private val leftRight = MappingSource.Stick(StickSource.LEFT_STICK, StickDirection.RIGHT)

    private fun pairPointing(vararg pressed: JoyconButton): PlayerState {
        stick()
        console.value = Console.PC
        return PlayerState(
            PlayerNumber.P1,
            left = ConnectedJoycon("l", Side.LEFT, "L", input = JoyconInput(pressed = pressed.map { it.id }.toSet())),
            right = ConnectedJoycon("r", Side.RIGHT, "R"),
        )
    }

    @Test
    fun `scroll on another stick waits for hold to scroll`() {
        val bindings = KeyBindings(mapOf(MouseAction.SCROLL_UP to listOf(rightUp), MouseAction.SCROLL_HOLD to listOf(zl)))

        assertFalse(MouseAction.SCROLL_UP in modes.actingBindings(pairPointing(), bindings).sources)
        assertTrue(MouseAction.SCROLL_UP in modes.actingBindings(pairPointing(JoyconButton.ZL), bindings).sources)
        assertEquals(ScrollAxes.NONE, modes.scrollAxesWithPointer(pairPointing(JoyconButton.ZL), bindings))
    }

    @Test
    fun `scroll left and right on another stick wait for hold to scroll`() {
        val rightRight = MappingSource.Stick(StickSource.RIGHT_STICK, StickDirection.RIGHT)
        val bindings = KeyBindings(mapOf(MouseAction.SCROLL_RIGHT to listOf(rightRight), MouseAction.SCROLL_HOLD to listOf(zl)))

        assertFalse(MouseAction.SCROLL_RIGHT in modes.actingBindings(pairPointing(), bindings).sources)
        assertTrue(MouseAction.SCROLL_RIGHT in modes.actingBindings(pairPointing(JoyconButton.ZL), bindings).sources)
    }

    @Test
    fun `with hold to scroll on None, scroll on another stick always scrolls`() {
        val bindings = KeyBindings(mapOf(MouseAction.SCROLL_UP to listOf(rightUp)))

        assertTrue(MouseAction.SCROLL_UP in modes.actingBindings(pairPointing(), bindings).sources)
    }

    @Test
    fun `scroll on the pointer stick turns it into the wheel only while hold to scroll is held`() {
        val bindings = KeyBindings(mapOf(MouseAction.SCROLL_UP to listOf(leftUp), MouseAction.SCROLL_HOLD to listOf(zl)))

        assertEquals(ScrollAxes.NONE, modes.scrollAxesWithPointer(pairPointing(), bindings))
        assertEquals(
            ScrollAxes(vertical = true, horizontal = false),
            modes.scrollAxesWithPointer(pairPointing(JoyconButton.ZL), bindings),
        )
    }

    @Test
    fun `scroll left or right on the pointer stick scrolls it sideways while hold to scroll is held`() {
        val bindings = KeyBindings(
            mapOf(MouseAction.SCROLL_UP to listOf(leftUp), MouseAction.SCROLL_RIGHT to listOf(leftRight), MouseAction.SCROLL_HOLD to listOf(zl)),
        )

        assertEquals(
            ScrollAxes(vertical = true, horizontal = true),
            modes.scrollAxesWithPointer(pairPointing(JoyconButton.ZL), bindings),
        )
    }

    @Test
    fun `the right stick points when chosen`() {
        setups.value = mapOf(PlayerNumber.P1 to JoyconMouseSetup(PointerControl.STICK, stick = StickSource.RIGHT_STICK))
        console.value = Console.PC
        val pair = PlayerState(PlayerNumber.P1, left = ConnectedJoycon("l", Side.LEFT, "L"), right = ConnectedJoycon("r", Side.RIGHT, "R"))

        assertEquals(StickSource.RIGHT_STICK, modes.pointerStickOf(pair))
    }

    private fun motion() {
        setups.value = mapOf(PlayerNumber.P1 to JoyconMouseSetup(PointerControl.MOTION))
    }

    @Test
    fun `motion starts off in a game, and switched on takes the pad`() {
        motion()

        assertFalse(modes.isOn(joycon2))
        modes.switch(joycon2)
        assertTrue(modes.pointsWithMotion(joycon2))
        assertTrue(modes.takesThePad(joycon2))
    }

    @Test
    fun `a controller without a gyroscope points with its stick instead of motion`() {
        motion()
        console.value = Console.PC
        val noGyro = PlayerState(PlayerNumber.P1, left = ConnectedJoycon("pro", Side.PRO, "Pro", input = JoyconInput(motionSupport = MotionSupport.None)))

        assertTrue(modes.pointsWithStick(noGyro))
        assertFalse(modes.pointsWithMotion(noGyro))
    }

    @Test
    fun `hold to pause acts only while motion points`() {
        val bindings = KeyBindings(mapOf(MouseAction.PAUSE_HOLD to listOf(MappingSource.Button(JoyconButton.ZR))))
        console.value = Console.PC

        assertTrue(MouseAction.PAUSE_HOLD !in modes.actingBindings(joycon2, bindings).sources)
        motion()
        assertTrue(MouseAction.PAUSE_HOLD in modes.actingBindings(joycon2, bindings).sources)
    }
}
