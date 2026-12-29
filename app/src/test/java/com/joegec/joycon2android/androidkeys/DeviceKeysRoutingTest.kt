package com.joegec.joycon2android.androidkeys

import com.joegec.joycon2android.buttonmapping.ConfirmPressUseCase
import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.ControllerMappingRepository
import com.joegec.joycon2android.buttonmapping.Grip
import com.joegec.joycon2android.buttonmapping.GRIP_KEY
import com.joegec.joycon2android.buttonmapping.JoyconSide
import com.joegec.joycon2android.buttonmapping.MappingSource
import com.joegec.joycon2android.buttonmapping.ObserveControllerMappingUseCase
import com.joegec.joycon2android.buttonmapping.ObserveHeldSidewaysUseCase
import com.joegec.joycon2android.buttonmapping.ObserveWiiControllerUseCase
import com.joegec.joycon2android.buttonmapping.PlayerBody
import com.joegec.joycon2android.buttonmapping.PressFeedbackRepository
import com.joegec.joycon2android.buttonmapping.StickDirection
import com.joegec.joycon2android.buttonmapping.StickSource
import com.joegec.joycon2android.buttonmapping.WiiController
import com.joegec.joycon2android.buttonmapping.WiiControllerRepository
import com.joegec.joycon2android.buttonmapping.targetKey
import com.joegec.joycon2android.gamepad.keyboard.KeyboardFrame
import com.joegec.joycon2android.gamepad.keyboard.KeyboardRepository
import com.joegec.joycon2android.gamepad.mouse.MouseFrame
import com.joegec.joycon2android.gamepad.mouse.MouseRepository
import com.joegec.joycon2android.model.AppUiState
import com.joegec.joycon2android.model.ConnectedJoycon
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.KeyboardKey
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import com.joegec.joycon2android.model.Side
import com.joegec.joycon2android.output.DeviceKeyKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceKeysRoutingTest {

    private val stored = MutableStateFlow(mapOf(KeyboardKey.ENTER.targetKey to MappingSource.Button(JoyconButton.A).id))
    private val mappings = object : ControllerMappingRepository {
        override fun observe(console: Console, body: PlayerBody): Flow<Map<String, String>> = stored
        override suspend fun set(console: Console, body: PlayerBody, targetKey: String, sourceId: String) = Unit
        override suspend fun replace(console: Console, body: PlayerBody, entries: Map<String, String>) = Unit
    }
    private val wiiControllers = object : WiiControllerRepository {
        override fun observe(console: Console, body: PlayerBody): Flow<WiiController?> = flowOf(null)
        override suspend fun set(console: Console, body: PlayerBody, controller: WiiController) = Unit
    }
    private val keyboard = object : KeyboardRepository {
        val frames = mutableListOf<KeyboardFrame>()
        val declared = mutableListOf<Set<KeyboardKey>>()
        override val enabled: StateFlow<Boolean> = MutableStateFlow(true)
        override fun enable() = Unit
        override fun disable() = Unit
        override fun declare(bound: Set<KeyboardKey>) { declared += bound }
        override fun push(frame: KeyboardFrame) { frames += frame }
    }
    private val mouse = object : MouseRepository {
        val frames = mutableListOf<MouseFrame>()
        override val enabled: StateFlow<Boolean> = MutableStateFlow(true)
        override fun enable() = Unit
        override fun disable() = Unit
        override fun push(frame: MouseFrame) { frames += frame }
    }
    private val feedback = object : PressFeedbackRepository {
        override fun confirmPress(player: PlayerState) = Unit
    }

    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val outputOn = MutableStateFlow(true)
    private val observeMapping = ObserveControllerMappingUseCase(mappings)
    private val observeHeldSideways = ObserveHeldSidewaysUseCase(
        observeMapping,
        ObserveWiiControllerUseCase(wiiControllers),
    )
    private val routing = DeviceKeysRouting(
        scope = scope,
        observeControllerMapping = observeMapping,
        observeHeldSideways = observeHeldSideways,
        console = MutableStateFlow(Console.SWITCH_PRO),
        runningConsoles = MutableStateFlow(setOf(Console.SWITCH_PRO)),
        outputOn = outputOn,
        activeBodies = MutableStateFlow(listOf(PlayerBody(PlayerNumber.P1, JoyconSide.RIGHT))),
        confirmPress = ConfirmPressUseCase(feedback),
        padEnabled = MutableStateFlow(true),
        keyboardRepository = keyboard,
        mouseRepository = mouse,
        readyShell = { null },
        onHome = {},
        nowMs = { 0L },
    )

    private val pressingA = PlayerState(
        PlayerNumber.P1,
        right = ConnectedJoycon("r", Side.RIGHT, "R", input = JoyconInput(pressed = setOf(JoyconButton.A.id))),
    )

    private fun route(player: PlayerState = pressingA) = routing.route(AppUiState(players = listOf(player)))

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun `a button bound to a keyboard key presses it, and the game doesn't get it`() {
        val routed = route()

        assertEquals(setOf(KeyboardKey.ENTER), keyboard.frames.single().keys)
        assertEquals(emptySet<String>(), routed.gamepad.single().state.pressed)
        assertEquals(emptySet<String>(), routed.dsu.single().pressed)
    }

    @Test
    fun `a stick bound to a key follows the grip`() {
        stored.value = mapOf(KeyboardKey.W.targetKey to MappingSource.Stick(StickSource.RIGHT_STICK, StickDirection.UP).id)
        // A right Joy-Con's rail is on the hardware's left.
        fun leaned(x: Int, y: Int) = pressingA.copy(right = pressingA.right!!.copy(input = JoyconInput(stickX = x, stickY = y)))

        route(leaned(x = 0, y = 2048))
        stored.value += GRIP_KEY to Grip.UPRIGHT.name
        route(leaned(x = 2048, y = 4095))

        assertEquals(listOf(setOf(KeyboardKey.W), setOf(KeyboardKey.W)), keyboard.frames.map { it.keys })
    }

    @Test
    fun `paused, neither the device keys nor the pad press anything until the controller lets go`() {
        routing.setDeviceKeysPaused(true)
        assertNothingPressed()

        routing.setDeviceKeysPaused(false)
        assertNothingPressed()

        route(pressingA.atRest())
        route()
        assertEquals(setOf(KeyboardKey.ENTER), keyboard.frames.last().keys)
    }

    private fun assertNothingPressed() {
        val routed = route()

        assertEquals(emptySet<KeyboardKey>(), keyboard.frames.last().keys)
        assertEquals(emptySet<String>(), routed.gamepad.single().state.pressed)
        assertEquals(emptySet<String>(), routed.dsu.single().pressed)
    }

    @Test
    fun `with the output off device keys press nothing`() {
        outputOn.value = false

        route()

        assertEquals(emptySet<KeyboardKey>(), keyboard.frames.single().keys)
    }

    @Test
    fun `each frame sends one keyboard report and one mouse report`() {
        route()
        route()

        assertEquals(2, keyboard.frames.size)
        assertEquals(2, mouse.frames.size)
    }

    @Test
    fun `a bound keyboard key is declared, and names the keyboard among the mapped keys`() {
        assertTrue(KeyboardKey.ENTER in keyboard.declared.last())
        assertTrue(DeviceKeyKind.KEYBOARD in routing.mappedKeys.value)
    }
}
