package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.androidkeys.OutputBindings
import com.joegec.joycon2android.buttonmapping.HoldCombo
import com.joegec.joycon2android.buttonmapping.KeyBindings
import com.joegec.joycon2android.buttonmapping.MappingSource
import com.joegec.joycon2android.buttonmapping.MouseCombo
import com.joegec.joycon2android.buttonmapping.MouseComboAction
import com.joegec.joycon2android.model.ConnectedJoycon
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import com.joegec.joycon2android.model.Side
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Test

class MouseModeToggleTest {

    private val combo = HoldCombo(listOf(MappingSource.Button(JoyconButton.Chat), MappingSource.Button(JoyconButton.RS)), HOLD_MILLIS)
    private val acting = MutableStateFlow(true)
    private val bindings = MutableStateFlow(mapOf(PlayerNumber.P1 to KeyBindings(mapOf(MouseCombo(MouseComboAction.TOGGLE, combo) to combo.sources))))
    private var now = 0L
    private val toggled = mutableListOf<PlayerNumber>()
    private val toggle = MouseModeToggle(OutputBindings(acting, bindings), { now }) { player, _ -> toggled += player.player }

    private fun player(vararg pressed: JoyconButton) = PlayerState(
        PlayerNumber.P1,
        right = ConnectedJoycon("r", Side.RIGHT, "R", input = JoyconInput(pressed = pressed.map { it.id }.toSet())),
    )

    private fun holdFor(millis: Long, vararg pressed: JoyconButton) {
        toggle.onFrame(listOf(player(*pressed)))
        now += millis
        toggle.onFrame(listOf(player(*pressed)))
    }

    @Test
    fun `holding the combo for a second flips the mouse`() {
        holdFor(HOLD_MILLIS, JoyconButton.Chat, JoyconButton.RS)

        assertEquals(listOf(PlayerNumber.P1), toggled)
    }

    @Test
    fun `a shorter hold does nothing`() {
        holdFor(HOLD_MILLIS - 1, JoyconButton.Chat, JoyconButton.RS)

        assertEquals(emptyList<PlayerNumber>(), toggled)
    }

    @Test
    fun `half the combo never toggles`() {
        holdFor(HOLD_MILLIS * 3, JoyconButton.Chat)

        assertEquals(emptyList<PlayerNumber>(), toggled)
    }

    @Test
    fun `holding on toggles once, and the next hold toggles again`() {
        holdFor(HOLD_MILLIS, JoyconButton.Chat, JoyconButton.RS)
        holdFor(HOLD_MILLIS, JoyconButton.Chat, JoyconButton.RS)
        assertEquals(listOf(PlayerNumber.P1), toggled)

        toggle.onFrame(listOf(player()))
        holdFor(HOLD_MILLIS, JoyconButton.Chat, JoyconButton.RS)

        assertEquals(listOf(PlayerNumber.P1, PlayerNumber.P1), toggled)
    }

    @Test
    fun `nothing toggles while device keys are paused`() {
        acting.value = false

        holdFor(HOLD_MILLIS, JoyconButton.Chat, JoyconButton.RS)

        assertEquals(emptyList<PlayerNumber>(), toggled)
    }

    @Test
    fun `a tap combo toggles as soon as it's all down`() {
        bindings.value = mapOf(PlayerNumber.P1 to KeyBindings(mapOf(MouseCombo(MouseComboAction.TOGGLE, combo.copy(holdMillis = 0)) to combo.sources)))

        toggle.onFrame(listOf(player(JoyconButton.Chat, JoyconButton.RS)))

        assertEquals(listOf(PlayerNumber.P1), toggled)
    }

    private companion object {
        const val HOLD_MILLIS = 1_000L
    }
}
