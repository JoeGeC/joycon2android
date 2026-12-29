package com.joegec.joycon2android.androidkeys

import com.joegec.joycon2android.KeyboardDeclarationPolicy
import com.joegec.joycon2android.buttonmapping.ConfirmPressUseCase
import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.JoyconMouseSetup
import com.joegec.joycon2android.buttonmapping.JoyconSide
import com.joegec.joycon2android.buttonmapping.KeyBindings
import com.joegec.joycon2android.buttonmapping.MouseCombo
import com.joegec.joycon2android.buttonmapping.ObserveJoyconMouseSetupsUseCase
import com.joegec.joycon2android.buttonmapping.ObserveControllerMappingUseCase
import com.joegec.joycon2android.buttonmapping.ObserveKeyBindingsUseCase
import com.joegec.joycon2android.buttonmapping.ObserveHeldSidewaysUseCase
import com.joegec.joycon2android.buttonmapping.PlayerBody
import com.joegec.joycon2android.buttonmapping.SetDeviceKeysPausedUseCase
import com.joegec.joycon2android.buttonmapping.androidKeyBindings
import com.joegec.joycon2android.buttonmapping.keyboardKeyBindings
import com.joegec.joycon2android.buttonmapping.menuControlsCombo
import com.joegec.joycon2android.buttonmapping.mouseActionBindings
import com.joegec.joycon2android.buttonmapping.mouseCombos
import com.joegec.joycon2android.buttonmapping.voiceTypingBindings
import com.joegec.joycon2android.gamepad.keyboard.DeclareKeyboardKeysUseCase
import com.joegec.joycon2android.gamepad.keyboard.KeyboardRepository
import com.joegec.joycon2android.gamepad.keyboard.PushKeyboardFrameUseCase
import com.joegec.joycon2android.gamepad.mouse.MouseRepository
import com.joegec.joycon2android.gamepad.mouse.PushMouseFrameUseCase
import com.joegec.joycon2android.gamepad.privileged.PrivilegedShell
import com.joegec.joycon2android.model.AndroidKey
import com.joegec.joycon2android.model.AppUiState
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.mouse.MouseModeStatus
import com.joegec.joycon2android.mouse.MouseRouting
import com.joegec.joycon2android.output.DeviceKeyKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Menu controls, Android keys, voice typing, keyboard keys and the Joy-Con mouse, from every running tab's mapping, in each frame. */
class DeviceKeysRouting(
    private val scope: CoroutineScope,
    private val observeControllerMapping: ObserveControllerMappingUseCase,
    private val observeHeldSideways: ObserveHeldSidewaysUseCase,
    console: StateFlow<Console>,
    private val runningConsoles: StateFlow<Set<Console>>,
    outputOn: Flow<Boolean>,
    private val activeBodies: StateFlow<List<PlayerBody>>,
    confirmPress: ConfirmPressUseCase,
    padEnabled: StateFlow<Boolean>,
    keyboardRepository: KeyboardRepository,
    mouseRepository: MouseRepository,
    readyShell: () -> PrivilegedShell?,
    onHome: () -> Unit,
    nowMs: () -> Long,
) {
    private val pause = DeviceKeysPause()
    val setDeviceKeysPaused = SetDeviceKeysPausedUseCase(pause)
    private val acting = combine(outputOn, pause.paused) { on, paused -> on && !paused }.stateIn(scope, SharingStarted.Eagerly, false)

    private val androidBindings = bindingsFor { entries, _, _ -> entries.androidKeyBindings() }
    private val menuCombos = bindingsFor { entries, _, _ -> entries.menuControlsCombo() }
    private val keyboardBindings = bindingsFor { entries, side, sideways -> entries.keyboardKeyBindings(side, sideways) }
    private val mouseBindings = bindingsFor { entries, side, sideways -> entries.mouseActionBindings(side, sideways) }

    private val observeJoyconMouseSetups = ObserveJoyconMouseSetupsUseCase(observeControllerMapping)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val mouseSetups: StateFlow<Map<PlayerNumber, JoyconMouseSetup>> = combine(runningConsoles, activeBodies, ::Pair)
        .flatMapLatest { (consoles, bodies) -> observeJoyconMouseSetups(consoles, bodies) }
        .stateIn(scope, SharingStarted.Eagerly, emptyMap())
    private val mouseUsers: StateFlow<Set<PlayerNumber>> = mouseSetups.map { it.keys }
        .stateIn(scope, SharingStarted.Eagerly, emptySet())

    // Every layout binds a combo, so only a player using the mouse can hold one.
    private val mouseCombos: StateFlow<Map<PlayerNumber, KeyBindings<MouseCombo>>> =
        combine(bindingsFor { entries, side, sideways -> entries.mouseCombos(side, sideways) }, mouseUsers) { combos, users ->
            combos.filterKeys { it in users }
        }.stateIn(scope, SharingStarted.Eagerly, emptyMap())

    private val menuControls = MenuControls(acting, menuCombos, keyboardRepository.enabled, nowMs) { confirmPress(it) }
    val menuPlayers: StateFlow<Set<PlayerNumber>> = menuControls.players

    private val homePresses = HomePresses(onHome)
    private val shellKeys = ShellAndroidKeyPresser(scope, readyShell)
    private val androidKeyRouter = AndroidKeyRouter(
        bindings = OutputBindings(acting, androidBindings),
        padEnabled = padEnabled,
        keyboardEnabled = keyboardRepository.enabled,
        pressKey = { key ->
            shellKeys.press(key)
            if (key == AndroidKey.HOME) onHome()
        },
    )
    private val keyboardKeyRouter = HeldKeyRouter(OutputBindings(acting, keyboardBindings)) { held ->
        copy(keyboard = keyboard.copy(keys = held))
    }
    private val voiceTyping = VoiceTypingSwitch(scope, ShellOutput(readyShell)::invoke)
    private val voiceTypingRouter = HeldKeyRouter(OutputBindings(acting, bindingsFor { entries, _, _ -> entries.voiceTypingBindings() })) { held ->
        voiceTyping.hold(held.isNotEmpty())
        this
    }
    private val pushKeyboardFrame = PushKeyboardFrameUseCase(keyboardRepository)
    private val mouseRouting = MouseRouting(
        setups = mouseSetups,
        resting = menuPlayers,
        console = console,
        acting = acting,
        actionBindings = mouseBindings,
        comboBindings = mouseCombos,
        enabled = mouseRepository.enabled,
        nowMs = nowMs,
        confirmPress = { confirmPress(it) },
        push = PushMouseFrameUseCase(mouseRepository)::invoke,
    )
    val mouseModeStatus: StateFlow<MouseModeStatus> = mouseRouting.status

    val mappedKeys: StateFlow<Set<DeviceKeyKind>> =
        combine(androidBindings, menuCombos, keyboardBindings, mouseUsers, ::mappedKeyKinds).stateIn(scope, SharingStarted.Eagerly, emptySet())

    private val keyboardDeclarationPolicy = KeyboardDeclarationPolicy(
        scope = scope,
        bound = keyboardBindings.map { bindings -> bindings.values.flatMapTo(mutableSetOf()) { it.sources.keys } },
        declare = DeclareKeyboardKeysUseCase(keyboardRepository)::invoke,
    ).also { it.start() }

    /** Presses this frame's keys and mouse, and returns the pad and DSU without what they took. */
    fun route(state: AppUiState): RoutedOutputs {
        pause.onFrame(state.activePlayers)
        val menu = menuControls.route(state)
        val routed = androidKeyRouter.route(menu.state)
            .let { keyboardKeyRouter.route(menu.state, it) }
            .let { voiceTypingRouter.route(menu.state, it) }
            .let { mouseRouting.route(menu.state, it) }
        val keyboard = routed.keyboard + menu.keyboard
        pushKeyboardFrame(keyboard)
        homePresses.onFrame(routed, keyboard)
        // Android reads the pad too: B is Back, and would close the dialog that's listening for it.
        return if (pause.paused.value) routed.withPadsAtRest(state.players.mapTo(mutableSetOf()) { it.player }) else routed
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <K> bindingsFor(
        bind: (entries: Map<String, String>, side: JoyconSide, heldSideways: Boolean) -> KeyBindings<K>,
    ): StateFlow<Map<PlayerNumber, KeyBindings<K>>> {
        val observe = ObserveKeyBindingsUseCase(observeControllerMapping, observeHeldSideways, bind)
        return combine(runningConsoles, activeBodies, ::Pair)
            .flatMapLatest { (consoles, bodies) -> observe(consoles, bodies) }
            .stateIn(scope, SharingStarted.Eagerly, emptyMap())
    }
}
