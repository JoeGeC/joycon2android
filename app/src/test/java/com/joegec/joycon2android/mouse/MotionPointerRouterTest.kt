package com.joegec.joycon2android.mouse

import com.joegec.joycon2android.androidkeys.OutputBindings
import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.JoyconMouseSetup
import com.joegec.joycon2android.buttonmapping.KeyBindings
import com.joegec.joycon2android.buttonmapping.MappingSource
import com.joegec.joycon2android.buttonmapping.PointerControl
import com.joegec.joycon2android.gamepad.mouse.MouseFrame
import com.joegec.joycon2android.model.AppUiState
import com.joegec.joycon2android.model.ConnectedJoycon
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.MouseAction
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import com.joegec.joycon2android.model.Side
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionPointerRouterTest {

    private val console = MutableStateFlow(Console.PC)
    private val modes = MouseModes(MutableStateFlow(mapOf(PlayerNumber.P1 to JoyconMouseSetup(PointerControl.MOTION))), console)
    private val pushed = mutableListOf<MouseFrame>()
    private var now = 0L
    private val router = MotionPointerRouter(
        enabled = MutableStateFlow(true),
        modes = modes,
        mouseActions = OutputBindings(
            MutableStateFlow(true),
            MutableStateFlow(mapOf(PlayerNumber.P1 to KeyBindings(mapOf(MouseAction.PAUSE_HOLD to listOf(MappingSource.Button(JoyconButton.ZR)))))),
        ),
        nowMs = { now },
        push = { pushed += it },
    )

    // 30 °/s about the face, held flat: accel reads 1 g out of the face.
    private fun turning(packetId: Int, vararg pressed: JoyconButton) = PlayerState(
        PlayerNumber.P1,
        right = ConnectedJoycon(
            "r", Side.RIGHT, "R",
            input = JoyconInput(packetId = packetId, gyroZ = 492, accelZ = 4096, pressed = pressed.map { it.id }.toSet()),
        ),
    )

    private fun routeReports(count: Int, vararg pressed: JoyconButton) = repeat(count) {
        now += 8
        router.route(AppUiState(players = listOf(turning(packetId = it, *pressed))))
    }

    @Test
    fun `turning the controller moves the pointer`() {
        routeReports(50)

        assertTrue(pushed.fold(MouseFrame(), MouseFrame::plus).dx != 0)
    }

    @Test
    fun `a report seen again, as a pair's other Joy-Con reports, isn't counted twice`() {
        val state = AppUiState(players = listOf(turning(packetId = 7)))

        router.route(state)
        router.route(state)

        assertEquals(1, pushed.size)
    }

    @Test
    fun `holding pause keeps the pointer still`() {
        routeReports(50, JoyconButton.ZR)

        assertEquals(MouseFrame(), pushed.fold(MouseFrame(), MouseFrame::plus))
    }

    @Test
    fun `with the mouse off, as it starts in a game, nothing points`() {
        console.value = Console.SWITCH_PRO

        routeReports(10)

        assertTrue(pushed.isEmpty())
    }
}
