package com.joegec.joycon2android.buttonmapping

import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.MouseAction
import org.junit.Assert.assertEquals
import org.junit.Test

class KeyBindingsWithoutTest {

    private val rightUp = MappingSource.Stick(StickSource.RIGHT_STICK, StickDirection.UP)
    private val leftUp = MappingSource.Stick(StickSource.LEFT_STICK, StickDirection.UP)
    private val zl = MappingSource.Button(JoyconButton.ZL)

    @Test
    fun `without a stick, keys keep their other sources and lose any left with none`() {
        val bindings = KeyBindings(
            mapOf(
                MouseAction.SCROLL_UP to listOf(rightUp, zl),
                MouseAction.SCROLL_DOWN to listOf(MappingSource.Stick(StickSource.RIGHT_STICK, StickDirection.DOWN)),
                MouseAction.MIDDLE_CLICK to listOf(leftUp),
            ),
        )

        val left = bindings.withoutStick(StickSource.RIGHT_STICK)

        assertEquals(mapOf(MouseAction.SCROLL_UP to listOf(zl), MouseAction.MIDDLE_CLICK to listOf(leftUp)), left.sources)
    }

    @Test
    fun `without a key drops only that key`() {
        val bindings = KeyBindings(mapOf(MouseAction.SCROLL_HOLD to listOf(zl), MouseAction.LEFT_CLICK to listOf(zl)))

        assertEquals(mapOf(MouseAction.LEFT_CLICK to listOf(zl)), bindings.without(MouseAction.SCROLL_HOLD).sources)
    }
}
