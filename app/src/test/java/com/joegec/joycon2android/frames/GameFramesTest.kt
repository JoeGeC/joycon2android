package com.joegec.joycon2android.frames

import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.ControllerMappingRepository
import com.joegec.joycon2android.buttonmapping.Grip
import com.joegec.joycon2android.buttonmapping.GRIP_KEY
import com.joegec.joycon2android.buttonmapping.JoyconSide
import com.joegec.joycon2android.buttonmapping.ObserveChordsUseCase
import com.joegec.joycon2android.buttonmapping.ObserveControllerMappingUseCase
import com.joegec.joycon2android.buttonmapping.ObserveHeldSidewaysUseCase
import com.joegec.joycon2android.buttonmapping.ObserveRumbleStrengthsUseCase
import com.joegec.joycon2android.buttonmapping.ObserveWiiControllerUseCase
import com.joegec.joycon2android.buttonmapping.PlayerBody
import com.joegec.joycon2android.buttonmapping.RUMBLE_PERCENT_KEY
import com.joegec.joycon2android.buttonmapping.WiiController
import com.joegec.joycon2android.buttonmapping.WiiControllerRepository
import com.joegec.joycon2android.buttonmapping.target.PadButton
import com.joegec.joycon2android.buttonmapping.target.SwitchProButton
import com.joegec.joycon2android.emulator.EdenSingleJoycons
import com.joegec.joycon2android.gamepad.GamepadFrame
import com.joegec.joycon2android.model.AppUiState
import com.joegec.joycon2android.model.ConnectedJoycon
import com.joegec.joycon2android.model.JoyconButton
import com.joegec.joycon2android.model.JoyconInput
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.model.PlayerState
import com.joegec.joycon2android.model.Side
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class GameFramesTest {

    private val body = PlayerBody(PlayerNumber.P1, JoyconSide.RIGHT)
    private val stored = MutableStateFlow(emptyMap<String, String>())
    private val repository = object : ControllerMappingRepository {
        override fun observe(console: Console, body: PlayerBody): Flow<Map<String, String>> = stored
        override suspend fun set(console: Console, body: PlayerBody, targetKey: String, sourceId: String) = Unit
        override suspend fun replace(console: Console, body: PlayerBody, entries: Map<String, String>) = Unit
    }
    private val observeMapping = ObserveControllerMappingUseCase(repository)
    private val singleJoycons = MutableStateFlow(emptySet<PlayerBody>())
    private val console = MutableStateFlow(Console.SWITCH_PRO)
    private val activeBodies = MutableStateFlow(listOf(body))
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val observeWiiController = ObserveWiiControllerUseCase(object : WiiControllerRepository {
        override fun observe(console: Console, body: PlayerBody): Flow<WiiController?> = flowOf(null)
        override suspend fun set(console: Console, body: PlayerBody, controller: WiiController) = Unit
    })
    private val observeHeldSideways = ObserveHeldSidewaysUseCase(observeMapping, observeWiiController)
    private val uprightJoycons = UprightJoycons(scope, observeHeldSideways, console, activeBodies)
    private val frames = GameFrames(
        scope = scope,
        observeControllerMapping = observeMapping,
        observeRumbleStrengths = ObserveRumbleStrengthsUseCase(observeMapping),
        observeHeldSideways = observeHeldSideways,
        observeChords = ObserveChordsUseCase(observeMapping, observeWiiController),
        edenSingleJoycons = EdenSingleJoycons(singleJoycons),
        uprightJoycons = uprightJoycons,
        console = console,
        activeBodies = activeBodies,
    )

    private val player = PlayerState(
        PlayerNumber.P1,
        right = ConnectedJoycon("r", Side.RIGHT, "R", input = JoyconInput(pressed = setOf(JoyconButton.Home.id))),
    )

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun `on Switch a Joy-Con set as single goes to the pad and DSU marked single`() {
        singleJoycons.value = setOf(body)

        assertEquals(true, frames.forGame(GamepadFrame(player)).state.asSingleJoycon)
        assertEquals(true, frames.forDsu(player).asSingleJoycon)
    }

    @Test
    fun `on another console a Joy-Con set as single isn't marked`() {
        singleJoycons.value = setOf(body)
        console.value = Console.GAMECUBE

        assertEquals(false, frames.forDsu(player).asSingleJoycon)
    }

    @Test
    fun `an Android game gets the pad through the player's Android layout, an emulator remaps it itself`() {
        assertNull(frames.forGame(GamepadFrame(player)).remapped)

        console.value = Console.ANDROID

        assertNotNull(frames.forGame(GamepadFrame(player)).remapped)
    }

    @Test
    fun `on GameCube a pair's Home, which its setup leaves unbound, never reaches the game`() {
        val pair = player.copy(left = ConnectedJoycon("l", Side.LEFT, "L"))
        activeBodies.value = listOf(PlayerBody(PlayerNumber.P1, JoyconSide.DUAL))
        console.value = Console.GAMECUBE

        assertEquals(emptySet<String>(), frames.forGame(GamepadFrame(pair)).gamepad.pressed)
    }

    @Test
    fun `an upright grip reaches the pad and motion only where the app doesn't set up the emulator`() {
        stored.value += GRIP_KEY to Grip.UPRIGHT.name

        val followsGrip = Console.entries.filter {
            console.value = it
            val marked = uprightJoycons.marked(AppUiState(players = listOf(player))).players.single()
            val pad = frames.forGame(GamepadFrame(marked)).state.isUpright
            assertEquals("$it", pad, frames.forDsu(marked).isUpright)
            pad
        }

        assertEquals(listOf(Console.ANDROID, Console.EMULATOR, Console.PC), followsGrip)
    }

    @Test
    fun `a held chord reaches an Android game as its target`() {
        console.value = Console.ANDROID
        stored.value = mapOf(PadButton.LStickClick.name to "Chat+Home")
        val held = player.withoutPressed(player.pressed).copy(heldChords = setOf("Chat+Home"))

        assertEquals(setOf(PadButton.LStickClick.slot.id), frames.forGame(GamepadFrame(held)).gamepad.pressed)
    }

    @Test
    fun `a held chord reaches an emulator as one button, on the pad and DSU`() {
        stored.value = mapOf(SwitchProButton.RStickClick.name to "Chat+Home")
        val held = player.withoutPressed(player.pressed).copy(heldChords = setOf("Chat+Home"))

        assertEquals(1, frames.forGame(GamepadFrame(held)).gamepad.pressed.size)
        assertEquals(frames.forGame(GamepadFrame(held)).gamepad, frames.forDsu(held).gamepad)
    }

    @Test
    fun `rumble follows the strength the game's mapping sets`() {
        stored.value = mapOf(RUMBLE_PERCENT_KEY to "60")

        assertEquals(mapOf(PlayerNumber.P1 to 60), frames.rumbleStrengths.value)
    }
}
