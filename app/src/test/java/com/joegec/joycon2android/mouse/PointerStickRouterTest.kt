package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.androidkeys.OutputBindings
import com.joegec.joycon2android.androidkeys.RoutedOutputs
import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.HeldPointer
import com.joegec.joycon2android.buttonmapping.JoyconMouseSetup
import com.joegec.joycon2android.buttonmapping.KeyBindings
import com.joegec.joycon2android.buttonmapping.MappingSource
import com.joegec.joycon2android.buttonmapping.StickDirection
import com.joegec.joycon2android.buttonmapping.StickSource
import com.joegec.joycon2android.gamepad.GamepadFrame
import com.joegec.joycon2android.gamepad.mouse.MouseFrame
import com.joegec.joycon2android.model.AppUiState
import com.joegec.joycon2android.model.ConnectedJoycon
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.MouseAction
import com.joegec.joycon2android.model.MouseSensor
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import com.joegec.joycon2android.model.Side
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Test

class PointerStickRouterTest {

    private val enabled = MutableStateFlow(true)
    private val console = MutableStateFlow(Console.PC)
    private val modes = MouseModes(
        MutableStateFlow(mapOf(PlayerNumber.P1 to JoyconMouseSetup(HeldPointer.STICK, speedPercent = 100))),
        console,
    )
    private val bindings = MutableStateFlow(
        mapOf(
            PlayerNumber.P1 to KeyBindings(
                mapOf(
                    MouseAction.SCROLL_HOLD to listOf(MappingSource.Button(JoyconButton.ZL)),
                    MouseAction.SCROLL_UP to listOf(MappingSource.Stick(StickSource.LEFT_STICK, StickDirection.UP)),
                ),
            ),
        ),
    )
    private val mouseActions = OutputBindings(MutableStateFlow(true), bindings)
    private var now = 0L
    private val pushed = mutableListOf<MouseFrame>()
    private val router = PointerStickRouter(enabled, modes, mouseActions, { now }) { pushed += it }

    private fun pair(leftX: Int, leftY: Int = CENTER, vararg pressed: JoyconButton) = PlayerState(
        PlayerNumber.P1,
        left = ConnectedJoycon(
            "l",
            Side.LEFT,
            "L",
            input = JoyconInput(stickX = leftX, stickY = leftY, pressed = pressed.map { it.id }.toSet()),
        ),
        right = ConnectedJoycon("r", Side.RIGHT, "R"),
    )

    private fun route(player: PlayerState): RoutedOutputs =
        router.route(AppUiState(players = listOf(player)), RoutedOutputs(listOf(GamepadFrame(player)), listOf(player)))

    @Test
    fun `the left stick moves the pointer and never reaches the game`() {
        route(pair(CENTER))
        now += 100
        val routed = route(pair(FULL))

        assertEquals(MouseFrame(dx = 200), pushed.last())
        assertEquals(CENTER, routed.gamepad.single().state.leftStickX)
        assertEquals(CENTER, routed.dsu.single().leftStickX)
    }

    @Test
    fun `while the right Joy-Con stands on the desk the stick moves nothing, but stays from the game`() {
        val onDesk = pair(FULL).copy(right = ConnectedJoycon("r", Side.RIGHT, "R", input = JoyconInput(accelX = 4096, mouse = MouseSensor(0, 0, 150))))
        route(pair(CENTER))
        now += 100
        val routed = route(onDesk)

        assertEquals(1, pushed.size)
        assertEquals(CENTER, routed.gamepad.single().state.leftStickX)
    }

    @Test
    fun `holding hold to scroll turns the wheel instead`() {
        route(pair(CENTER))
        now += 100
        route(pair(CENTER, FULL, JoyconButton.ZL))

        assertEquals(MouseFrame(wheel = 2), pushed.last())
    }

    @Test
    fun `with the mouse off the game keeps the stick`() {
        console.value = Console.SWITCH_PRO

        val routed = route(pair(FULL))

        assertEquals(emptyList<MouseFrame>(), pushed)
        assertEquals(FULL, routed.gamepad.single().state.leftStickX)
    }

    @Test
    fun `while the mouse device is down the game keeps the stick`() {
        enabled.value = false

        val routed = route(pair(FULL))

        assertEquals(FULL, routed.gamepad.single().state.leftStickX)
    }

    private companion object {
        const val CENTER = 2048
        const val FULL = 4095
    }
}
