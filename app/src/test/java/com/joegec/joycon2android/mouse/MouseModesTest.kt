package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.HeldPointer
import com.joegec.joycon2android.buttonmapping.HoldCombo
import com.joegec.joycon2android.buttonmapping.JoyconMouseSetup
import com.joegec.joycon2android.buttonmapping.KeyBindings
import com.joegec.joycon2android.buttonmapping.MappingSource
import com.joegec.joycon2android.buttonmapping.MouseCombo
import com.joegec.joycon2android.buttonmapping.MouseComboAction
import com.joegec.joycon2android.buttonmapping.StickDirection
import com.joegec.joycon2android.buttonmapping.StickSource
import com.joegec.joycon2android.gamepad.mouse.ScrollAxes
import com.joegec.joycon2android.model.ConnectedJoycon
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.MotionSupport
import com.joegec.joycon2android.model.MouseAction
import com.joegec.joycon2android.model.MouseSensor
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import com.joegec.joycon2android.model.Side
import kotlinx.coroutines.flow.MutableStateFlow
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
        setups.value = mapOf(PlayerNumber.P1 to JoyconMouseSetup(HeldPointer.STICK))
    }

    private fun held(pointer: HeldPointer) {
        setups.value = mapOf(PlayerNumber.P1 to JoyconMouseSetup(pointer))
    }

    private val joycon2OnDesk = PlayerState(
        PlayerNumber.P1,
        right = ConnectedJoycon("r", Side.RIGHT, "R", input = JoyconInput(accelX = 4096, mouse = MouseSensor(0, 0, 150))),
    )

    @Test
    fun `unset, a Joy-Con 2 points on the desk, on from the start, and holds no pointer`() {
        assertTrue(modes.movesOnDesk(joycon2))
        assertEquals(HeldPointer.OFF, modes.heldPointerOf(joycon2))
        assertFalse(modes.pointsWithController(joycon2))
    }

    @Test
    fun `with a held pointer in a game the desk starts off with it, and the toggle turns both on`() {
        stick()
        assertFalse(modes.movesOnDesk(joycon2))

        modes.switch(joycon2)

        assertTrue(modes.movesOnDesk(joycon2))
        assertTrue(modes.pointsWithStick(joycon2))
    }

    @Test
    fun `the desk mouse switched off moves nothing`() {
        setups.value = mapOf(PlayerNumber.P1 to JoyconMouseSetup(desk = false))

        assertFalse(modes.movesOnDesk(joycon2))
    }

    @Test
    fun `the desk and a held pointer both stay on, and the held one waits while a Joy-Con is on the desk`() {
        held(HeldPointer.STICK)
        modes.switch(joycon2)

        assertTrue(modes.movesOnDesk(joycon2))
        assertTrue(modes.pointsWithStick(joycon2))
        assertFalse(modes.deskHasPointer(joycon2))
        assertTrue(modes.deskHasPointer(joycon2OnDesk))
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
    fun `a held pointer switched on stays on when the layout changes Stick to Motion`() {
        stick()
        modes.switch(joycon2)

        held(HeldPointer.MOTION)

        assertTrue(modes.pointsWithMotion(joycon2))
    }

    @Test
    fun `a held pointer switched off stays off when Motion changes to Stick in Mouse & keys`() {
        console.value = Console.PC
        held(HeldPointer.MOTION)
        modes.switch(joycon2)

        stick()

        assertFalse(modes.isOn(joycon2))
    }

    @Test
    fun `Toggle Stick-Motion flips stick to motion, turns it on, and shows it`() {
        stick()

        modes.switchPointer(joycon2)

        assertTrue(modes.pointsWithMotion(joycon2))
        assertEquals(
            MouseModeStatus(on = setOf(PlayerNumber.P1), pointers = mapOf(PlayerNumber.P1 to HeldPointer.MOTION)),
            modes.status(listOf(joycon2)),
        )
    }

    @Test
    fun `switching back to the layout's pointer no longer shows as switched`() {
        stick()
        modes.switchPointer(joycon2)

        modes.switchPointer(joycon2)

        assertTrue(modes.pointsWithStick(joycon2))
        assertEquals(MouseModeStatus(on = setOf(PlayerNumber.P1)), modes.status(listOf(joycon2)))
    }

    @Test
    fun `Toggle Stick-Motion does nothing without motion, nor with hands off`() {
        val noGyro = PlayerState(PlayerNumber.P1, left = ConnectedJoycon("pro", Side.PRO, "Pro", input = JoyconInput(motionSupport = MotionSupport.None)))
        stick()
        modes.switchPointer(noGyro)
        assertFalse(modes.isOn(noGyro))

        held(HeldPointer.OFF)
        modes.switchPointer(joycon2)
        assertEquals(HeldPointer.OFF, modes.heldPointerOf(joycon2))
    }

    @Test
    fun `without motion, Toggle Stick-Motion drops out and Toggle on-off stays`() {
        val noGyro = PlayerState(PlayerNumber.P1, left = ConnectedJoycon("pro", Side.PRO, "Pro", input = JoyconInput(motionSupport = MotionSupport.None)))
        val toggle = MouseCombo(MouseComboAction.TOGGLE, HoldCombo(listOf(zl)))
        val switching = MouseCombo(MouseComboAction.SWITCH_POINTER, HoldCombo(listOf(rightUp)))
        val combos = KeyBindings(mapOf(toggle to toggle.hold.sources, switching to switching.hold.sources))
        stick()

        assertEquals(setOf(toggle), modes.actingCombos(noGyro, combos).sources.keys)
        assertEquals(setOf(toggle, switching), modes.actingCombos(joycon2, combos).sources.keys)
    }

    @Test
    fun `a player who leaves starts where their choice does when they're back`() {
        stick()
        modes.switch(joycon2)

        modes.keepOnly(emptyList())

        assertFalse(modes.isOn(joycon2))
    }

    @Test
    fun `unset, a controller without the desk sensor holds the stick`() {
        assertEquals(HeldPointer.STICK, modes.heldPointerOf(pro))
        assertFalse(modes.isOn(pro))
    }

    @Test
    fun `a player not using the mouse has no setup and no mouse`() {
        setups.value = emptyMap()

        assertEquals(null, modes.setupOf(joycon2))
        assertFalse(modes.isOn(joycon2))
    }

    @Test
    fun `with hands off the toggle switches the desk`() {
        modes.switch(joycon2)

        assertFalse(modes.movesOnDesk(joycon2))
        assertEquals(MouseModeStatus(off = setOf(PlayerNumber.P1)), modes.status(listOf(joycon2)))
    }

    @Test
    fun `with nothing that points the toggle has nothing to switch`() {
        setups.value = mapOf(PlayerNumber.P1 to JoyconMouseSetup(desk = false))

        modes.switch(joycon2)

        assertFalse(modes.canToggle(joycon2))
        assertEquals(MouseModeStatus(), modes.status(listOf(joycon2)))
    }

    @Test
    fun `holding the stick, the pointer stick's bindings drop out, and with no held pointer hold to scroll does`() {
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
        setups.value = mapOf(PlayerNumber.P1 to JoyconMouseSetup(HeldPointer.STICK, stick = StickSource.RIGHT_STICK))
        console.value = Console.PC
        val pair = PlayerState(PlayerNumber.P1, left = ConnectedJoycon("l", Side.LEFT, "L"), right = ConnectedJoycon("r", Side.RIGHT, "R"))

        assertEquals(StickSource.RIGHT_STICK, modes.pointerStickOf(pair))
    }

    private fun motion() {
        setups.value = mapOf(PlayerNumber.P1 to JoyconMouseSetup(HeldPointer.MOTION))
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
