package com.joegec.joycon2android.androidkeys

import com.joegec.joycon2android.gamepad.keyboard.KeyboardFrame
import com.joegec.joycon2android.model.AndroidKey
import com.joegec.joycon2android.model.ConnectedJoycon
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.KeyboardKey
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import com.joegec.joycon2android.model.Side
import org.junit.Assert.assertEquals
import org.junit.Test

class MenuKeysTest {

    private fun left(upright: Boolean, vararg pressed: JoyconButton, x: Int = 2048, y: Int = 2048) = PlayerState(
        PlayerNumber.P1,
        left = ConnectedJoycon("l", Side.LEFT, "L", input = JoyconInput(pressed = pressed.map { it.id }.toSet(), stickX = x, stickY = y)),
        upright = upright,
    )

    private fun keys(player: PlayerState, wasHeld: Set<KeyboardKey> = emptySet()) = MenuKeys.of(player, wasHeld).keys

    @Test
    fun `a sideways left Joy-Con selects with the button in A's place and goes back with B's`() {
        assertEquals(KeyboardFrame(keys = setOf(KeyboardKey.ENTER)), MenuKeys.of(left(false, JoyconButton.Down), emptySet()))
        assertEquals(KeyboardFrame(androidKeys = setOf(AndroidKey.BACK)), MenuKeys.of(left(false, JoyconButton.Left), emptySet()))
    }

    @Test
    fun `an upright left Joy-Con selects with its right button and goes back with its bottom one`() {
        assertEquals(KeyboardFrame(keys = setOf(KeyboardKey.ENTER)), MenuKeys.of(left(true, JoyconButton.Right), emptySet()))
        assertEquals(KeyboardFrame(androidKeys = setOf(AndroidKey.BACK)), MenuKeys.of(left(true, JoyconButton.Down), emptySet()))
        assertEquals(KeyboardFrame(), MenuKeys.of(left(true, JoyconButton.Up, JoyconButton.Left), emptySet()))
    }

    @Test
    fun `an upright left Joy-Con also selects with the stick click and goes back with minus`() {
        assertEquals(setOf(KeyboardKey.ENTER), keys(left(true, JoyconButton.LS)))
        assertEquals(setOf(AndroidKey.BACK), MenuKeys.of(left(true, JoyconButton.Minus), emptySet()).androidKeys)
    }

    @Test
    fun `the stick moves as the player holds it`() {
        assertEquals(setOf(KeyboardKey.UP), keys(left(true, y = 4095)))
        assertEquals(setOf(KeyboardKey.UP), keys(left(false, x = 4095)))
    }

    @Test
    fun `a diagonal moves one way only`() {
        assertEquals(setOf(KeyboardKey.UP), keys(left(true, x = 3500, y = 4000)))
    }

    @Test
    fun `a held direction lets go below the tilt that pressed it`() {
        val slightly = left(true, y = 2048 + 900)

        assertEquals(emptySet<KeyboardKey>(), keys(slightly))
        assertEquals(setOf(KeyboardKey.UP), keys(slightly, wasHeld = setOf(KeyboardKey.UP)))
    }
}
