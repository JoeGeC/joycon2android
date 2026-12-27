package com.joegec.joycon2android.androidkeys

import com.joegec.joycon2android.buttonmapping.MENU_CONTROLS_KEY
import com.joegec.joycon2android.buttonmapping.menuControlsCombo
import com.joegec.joycon2android.model.AppUiState
import com.joegec.joycon2android.model.ConnectedJoycon
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.KeyboardKey
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import com.joegec.joycon2android.model.Side
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Test

class MenuControlsTest {

    private val acting = MutableStateFlow(true)
    private val combos = MutableStateFlow(mapOf(PlayerNumber.P1 to mapOf(MENU_CONTROLS_KEY to "Chat").menuControlsCombo()))
    private val keyboardEnabled = MutableStateFlow(true)
    private var now = 0L
    private var confirmed = 0
    private val menu = MenuControls(acting, combos, keyboardEnabled, { now }) { confirmed++ }

    private fun player(vararg pressed: JoyconButton, number: PlayerNumber = PlayerNumber.P1) = PlayerState(
        number,
        right = ConnectedJoycon("r$number", Side.RIGHT, "R", input = JoyconInput(pressed = pressed.map { it.id }.toSet())),
    )

    private fun route(vararg players: PlayerState) = menu.route(AppUiState(players = players.toList()))

    private fun hold(millis: Long) {
        route(player(JoyconButton.Chat))
        now += millis
        route(player(JoyconButton.Chat))
    }

    private fun MenuFrame.pressed(index: Int = 0) = state.players[index].pressed

    @Test
    fun `off, the game gets the buttons and the menus nothing`() {
        val frame = route(player(JoyconButton.X))

        assertEquals(setOf(JoyconButton.X.id), frame.pressed())
        assertEquals(emptySet<KeyboardKey>(), frame.keyboard.keys)
    }

    @Test
    fun `on, the menus get the buttons and the game nothing, until held again`() {
        hold(1_000)
        route(player())
        // X is in A's place on a sideways right Joy-Con.
        val inMenu = route(player(JoyconButton.X))
        hold(1_000)
        route(player())
        val inGame = route(player(JoyconButton.X))

        assertEquals(setOf(KeyboardKey.ENTER), inMenu.keyboard.keys)
        assertEquals(emptySet<String>(), inMenu.pressed())
        assertEquals(emptySet<KeyboardKey>(), inGame.keyboard.keys)
        assertEquals(setOf(JoyconButton.X.id), inGame.pressed())
        assertEquals(2, confirmed)
    }

    @Test
    fun `holding on switches once`() {
        hold(1_000)
        hold(5_000)

        assertEquals(setOf(PlayerNumber.P1), menu.players.value)
        assertEquals(1, confirmed)
    }

    @Test
    fun `the combo is kept from the game while held, and is a tap if let go early`() {
        assertEquals(emptySet<String>(), route(player(JoyconButton.Chat)).pressed())
        now += 300
        assertEquals(setOf(JoyconButton.Chat.id), route(player()).pressed())
        assertEquals(emptySet<String>(), route(player()).pressed())
        assertEquals(emptySet<PlayerNumber>(), menu.players.value)
    }

    @Test
    fun `other players keep playing`() {
        hold(1_000)

        val frame = route(player(), player(JoyconButton.X, number = PlayerNumber.P2))

        assertEquals(setOf(JoyconButton.X.id), frame.pressed(index = 1))
        assertEquals(emptySet<KeyboardKey>(), frame.keyboard.keys)
    }

    @Test
    fun `without the keyboard, or once unbound, the game has the controller back`() {
        hold(1_000)
        keyboardEnabled.value = false
        assertEquals(setOf(JoyconButton.X.id), route(player(JoyconButton.X)).pressed())
        assertEquals(emptySet<PlayerNumber>(), menu.players.value)

        keyboardEnabled.value = true
        route(player())
        hold(1_000)
        combos.value = emptyMap()
        assertEquals(setOf(JoyconButton.X.id), route(player(JoyconButton.X)).pressed())
    }

    @Test
    fun `paused by the mapping editor, it presses nothing and stays on`() {
        hold(1_000)
        route(player())
        acting.value = false
        assertEquals(emptySet<KeyboardKey>(), route(player(JoyconButton.X)).keyboard.keys)

        acting.value = true
        assertEquals(setOf(KeyboardKey.ENTER), route(player(JoyconButton.X)).keyboard.keys)
    }
}
