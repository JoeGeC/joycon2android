package com.joegec.joycon2android.androidkeys

import com.joegec.joycon2android.gamepad.GamepadFrame
import com.joegec.joycon2android.gamepad.keyboard.KeyboardFrame
import com.joegec.joycon2android.model.AndroidKey
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import org.junit.Assert.assertEquals
import org.junit.Test

class HomePressesTest {

    private var presses = 0
    private val homePresses = HomePresses { presses++ }

    private fun pad(vararg keys: AndroidKey) =
        RoutedOutputs(gamepad = listOf(GamepadFrame(PlayerState(PlayerNumber.P1), keys.toSet())), dsu = emptyList())

    @Test
    fun `a hold on the pad is one press`() {
        repeat(3) { homePresses.onFrame(pad(AndroidKey.HOME), KeyboardFrame()) }
        homePresses.onFrame(pad(), KeyboardFrame())
        homePresses.onFrame(pad(AndroidKey.HOME), KeyboardFrame())

        assertEquals(2, presses)
    }

    @Test
    fun `the keyboard's Home counts and Back doesn't`() {
        homePresses.onFrame(pad(AndroidKey.BACK), KeyboardFrame(androidKeys = setOf(AndroidKey.BACK)))
        homePresses.onFrame(pad(), KeyboardFrame(androidKeys = setOf(AndroidKey.HOME)))

        assertEquals(1, presses)
    }
}
