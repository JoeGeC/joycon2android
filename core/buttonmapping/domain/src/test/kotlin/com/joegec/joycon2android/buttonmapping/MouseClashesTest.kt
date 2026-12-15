package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.buttonmapping.preset.WasdMouseMapping
import com.joegec.joycon2android.model.KeyboardKey
import com.joegec.joycon2android.model.MouseAction
import org.junit.Assert.assertEquals
import org.junit.Test

class MouseClashesTest {

    private val wasd = MappingLayouts.entriesOf(Console.PC, JoyconSide.DUAL, WasdMouseMapping)

    private fun wasdWith(vararg changes: Pair<String, String>) = wasd + changes

    @Test
    fun `WASD as shipped has no clash`() {
        assertEquals(emptyList<MouseClash>(), wasd.mouseClashes(JoyconSide.DUAL, setOf(HeldPointer.STICK)))
    }

    @Test
    fun `pointing with the walking stick clashes with its keys`() {
        val entries = wasdWith(POINTER_STICK_KEY to pointerStickEntry(StickSource.LEFT_STICK))

        val clash = entries.mouseClashes(JoyconSide.DUAL, setOf(HeldPointer.STICK)).single()

        val walk = listOf(KeyboardKey.W, KeyboardKey.A, KeyboardKey.S, KeyboardKey.D).map { it.targetKey }.toSet()
        assertEquals(MouseClash.PointerStick(StickSource.LEFT_STICK, walk), clash)
    }

    @Test
    fun `hold to scroll on a button that presses a key clashes with it`() {
        val entries = wasdWith(MouseAction.SCROLL_HOLD.targetKey to "ZL")

        val clash = entries.mouseClashes(JoyconSide.DUAL, setOf(HeldPointer.STICK)).single()

        assertEquals(MouseClash.Hold(MouseAction.SCROLL_HOLD, setOf("ZL"), setOf(KeyboardKey.TAB.targetKey)), clash)
    }

    @Test
    fun `hold to scroll on a click's button clashes with the click`() {
        val entries = mapOf(MouseAction.SCROLL_HOLD.targetKey to "R", MouseAction.LEFT_CLICK.targetKey to "R")

        val clash = entries.mouseClashes(JoyconSide.DUAL, setOf(HeldPointer.STICK)).single()

        assertEquals(setOf(MouseAction.LEFT_CLICK.targetKey), clash.others)
    }

    @Test
    fun `with no held pointer nothing clashes, as neither the pointer stick nor hold to scroll acts`() {
        val entries = wasdWith(POINTER_STICK_KEY to pointerStickEntry(StickSource.LEFT_STICK), MouseAction.SCROLL_HOLD.targetKey to "ZL")

        assertEquals(emptyList<MouseClash>(), entries.mouseClashes(JoyconSide.DUAL, emptySet<HeldPointer>()))
    }

    @Test
    fun `a lone Joy-Con points with its own stick whatever is stored`() {
        val entries = mapOf(
            KeyboardKey.W.targetKey to "RIGHT_STICK_UP",
            POINTER_STICK_KEY to pointerStickEntry(StickSource.LEFT_STICK),
        )

        val clash = entries.mouseClashes(JoyconSide.RIGHT, setOf(HeldPointer.STICK)).single()

        assertEquals(MouseClash.PointerStick(StickSource.RIGHT_STICK, setOf(KeyboardKey.W.targetKey)), clash)
    }

    @Test
    fun `WASD as shipped has no clash with motion either`() {
        assertEquals(emptyList<MouseClash>(), wasd.mouseClashes(JoyconSide.DUAL, setOf(HeldPointer.MOTION)))
    }

    @Test
    fun `with motion, hold to pause on a button that presses a key clashes with it, and hold to scroll doesn't`() {
        val entries = wasdWith(MouseAction.PAUSE_HOLD.targetKey to "ZL", MouseAction.SCROLL_HOLD.targetKey to "ZL")

        val clash = entries.mouseClashes(JoyconSide.DUAL, setOf(HeldPointer.MOTION)).single()

        assertEquals(MouseClash.Hold(MouseAction.PAUSE_HOLD, setOf("ZL"), setOf(KeyboardKey.TAB.targetKey)), clash)
    }

    @Test
    fun `with no held pointer nothing clashes with motion's rows either`() {
        val entries = wasdWith(MouseAction.PAUSE_HOLD.targetKey to "ZL", POINTER_STICK_KEY to pointerStickEntry(StickSource.LEFT_STICK))

        assertEquals(emptyList<MouseClash>(), entries.mouseClashes(JoyconSide.DUAL, emptySet<HeldPointer>()))
    }
}
