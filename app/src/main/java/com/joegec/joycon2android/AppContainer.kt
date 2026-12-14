package com.joegec.joycon2android

import androidx.glance.appwidget.updateAll
import com.joegec.joycon2android.ble.ScanReadiness
import com.joegec.joycon2android.output.selected
import com.joegec.joycon2android.widget.HomeWidget
import com.joegec.joycon2android.widget.HomeWidgetRefreshPolicy
import com.joegec.joycon2android.widget.HomeWidgetState
import com.joegec.joycon2android.widget.HomeWidgetStateSource
import android.content.Context
import android.os.SystemClock
import com.joegec.joycon2android.connection.ConnectionPriorityRepository
import com.joegec.joycon2android.connection.ControllerRepository
import com.joegec.joycon2android.connection.ControllerTypePreferencesDataStore
import com.joegec.joycon2android.connection.DisconnectControllerUseCase
import com.joegec.joycon2android.connection.Joycon2Manager
import com.joegec.joycon2android.connection.SetHighConnectionPriorityUseCase
import com.joegec.joycon2android.connection.StartScanUseCase
import com.joegec.joycon2android.connection.StopScanUseCase
import com.joegec.joycon2android.container.AlertsContainer
import com.joegec.joycon2android.container.MappingContainer
import com.joegec.joycon2android.container.SettingsContainer
import com.joegec.joycon2android.container.SupportContainer
import com.joegec.joycon2android.androidkeys.AndroidKeyRouter
import com.joegec.joycon2android.androidkeys.DeviceKeysPause
import com.joegec.joycon2android.androidkeys.HeldKeyRouter
import com.joegec.joycon2android.androidkeys.OutputBindings
import com.joegec.joycon2android.androidkeys.ShellAndroidKeyPresser
import com.joegec.joycon2android.buttonmapping.ConfirmPressUseCase
import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.HoldCombo
import com.joegec.joycon2android.buttonmapping.JoyconMouseSetup
import com.joegec.joycon2android.buttonmapping.KeyBindings
import com.joegec.joycon2android.buttonmapping.ObserveJoyconMouseSetupsUseCase
import com.joegec.joycon2android.buttonmapping.ObserveKeyBindingsUseCase
import com.joegec.joycon2android.buttonmapping.androidKeyBindings
import com.joegec.joycon2android.buttonmapping.keyboardKeyBindings
import com.joegec.joycon2android.buttonmapping.mouseActionBindings
import com.joegec.joycon2android.buttonmapping.mouseModeCombos
import com.joegec.joycon2android.buttonmapping.PlayerBody
import com.joegec.joycon2android.buttonmapping.body
import com.joegec.joycon2android.buttonmapping.SetDeviceKeysPausedUseCase
import com.joegec.joycon2android.assignment.AssignmentRepository
import com.joegec.joycon2android.assignment.ComboAssignmentDetector
import com.joegec.joycon2android.assignment.PlayerAssignmentManager
import com.joegec.joycon2android.assignment.PlayerStateResolver
import com.joegec.joycon2android.emulator.DeviceScreens
import com.joegec.joycon2android.emulator.EmulatorLauncher
import com.joegec.joycon2android.emulator.EmulatorSetup
import com.joegec.joycon2android.emulator.dolphinGamepadIds
import com.joegec.joycon2android.emulator.edenGamepads
import com.joegec.joycon2android.session.AssignControllerUseCase
import com.joegec.joycon2android.session.ObserveSessionUseCase
import com.joegec.joycon2android.session.SessionCoordinator
import com.joegec.joycon2android.session.SetControllerTypeUseCase
import com.joegec.joycon2android.session.UnassignControllerUseCase
import com.joegec.joycon2android.dsu.DisableDsuUseCase
import com.joegec.joycon2android.dsu.DsuRepository
import com.joegec.joycon2android.dsu.DsuServer
import com.joegec.joycon2android.dsu.EnableDsuUseCase
import com.joegec.joycon2android.dsu.ObserveDsuStatusUseCase
import com.joegec.joycon2android.dsu.PushDsuPadDataUseCase
import com.joegec.joycon2android.settings.SetDeviceMotionBlockedUseCase
import com.joegec.joycon2android.emulator.EdenDeviceMotionBlocker
import com.joegec.joycon2android.gamepad.DisableGamepadUseCase
import com.joegec.joycon2android.gamepad.EnableGamepadUseCase
import com.joegec.joycon2android.gamepad.AndroidPadLayout
import com.joegec.joycon2android.gamepad.GamepadFrame
import com.joegec.joycon2android.gamepad.GamepadManager
import com.joegec.joycon2android.gamepad.GamepadOutput
import com.joegec.joycon2android.gamepad.GamepadRepository
import com.joegec.joycon2android.gamepad.ObserveAndroidPadLayoutsUseCase
import com.joegec.joycon2android.gamepad.ObserveUnreadHomeUseCase
import com.joegec.joycon2android.gamepad.UnreadHome
import com.joegec.joycon2android.gamepad.ObserveGamepadStatusUseCase
import com.joegec.joycon2android.gamepad.ObserveShizukuAvailabilityUseCase
import com.joegec.joycon2android.gamepad.OnPlayerAssignedUseCase
import com.joegec.joycon2android.gamepad.OnPlayerUnassignedUseCase
import com.joegec.joycon2android.gamepad.privileged.PrivilegedAccess
import com.joegec.joycon2android.gamepad.PushGamepadStateUseCase
import com.joegec.joycon2android.gamepad.keyboard.KeyboardOutput
import com.joegec.joycon2android.gamepad.keyboard.ObserveKeyboardEnabledUseCase
import com.joegec.joycon2android.gamepad.keyboard.KeyboardRepository
import com.joegec.joycon2android.gamepad.keyboard.DeclareKeyboardKeysUseCase
import com.joegec.joycon2android.gamepad.keyboard.PushKeyboardFrameUseCase
import com.joegec.joycon2android.gamepad.keyboard.SetKeyboardEnabledUseCase
import com.joegec.joycon2android.gamepad.mouse.MouseOutput
import com.joegec.joycon2android.gamepad.mouse.MouseRepository
import com.joegec.joycon2android.gamepad.mouse.ObserveMouseEnabledUseCase
import com.joegec.joycon2android.gamepad.mouse.PushMouseFrameUseCase
import com.joegec.joycon2android.gamepad.mouse.SetMouseEnabledUseCase
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.mouse.MouseModeStatus
import com.joegec.joycon2android.mouse.MouseRouting
import com.joegec.joycon2android.model.PlayerState
import com.joegec.joycon2android.output.DeviceKeyKind
import com.joegec.joycon2android.output.EmulatorTarget
import com.joegec.joycon2android.output.ObserveOutputOnUseCase
import com.joegec.joycon2android.output.ObservePlayingUseCase
import com.joegec.joycon2android.output.OutputDevice
import com.joegec.joycon2android.output.OutputPlan
import com.joegec.joycon2android.output.Playing
import com.joegec.joycon2android.output.PlayingDataStore
import com.joegec.joycon2android.output.PlayingRepository
import com.joegec.joycon2android.output.PlayingSelection
import com.joegec.joycon2android.output.SelectEmulatorUseCase
import com.joegec.joycon2android.output.SetMotionUseCase
import com.joegec.joycon2android.output.SetPadUseCase
import com.joegec.joycon2android.output.SetPlayingUseCase
import com.joegec.joycon2android.output.StartOutputsUseCase
import com.joegec.joycon2android.output.StopOutputsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Composition root: docs/architecture.md#composition-root--appcontainer */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // --- Connection (BLE) ---
    private val joycon2Manager = Joycon2Manager(appContext, scope, ControllerTypePreferencesDataStore(appContext))
    val controllerRepository: ControllerRepository = joycon2Manager
    private val connectionPriorityRepository: ConnectionPriorityRepository = joycon2Manager
    private val setHighConnectionPriority = SetHighConnectionPriorityUseCase(connectionPriorityRepository)
    val startScan = StartScanUseCase(controllerRepository)
    val stopScan = StopScanUseCase(controllerRepository)
    val disconnectController = DisconnectControllerUseCase(controllerRepository)

    val settings = SettingsContainer(appContext)
    val mapping = MappingContainer(appContext, scope)
    val support = SupportContainer(appContext)

    // --- DSU ---
    private val dsuRepository: DsuRepository = DsuServer(scope)
    private val enableDsu = EnableDsuUseCase(dsuRepository)
    private val disableDsu = DisableDsuUseCase(dsuRepository)
    val pushDsuPadData = PushDsuPadDataUseCase(dsuRepository)
    val observeDsuStatus = ObserveDsuStatusUseCase(dsuRepository)


    // --- Assignment ---
    val assignmentRepository: AssignmentRepository = PlayerAssignmentManager()

    // --- Gamepad + privileged access ---
    private val privilegedAccess = PrivilegedAccess()
    private val gamepadRepository: GamepadRepository =
        GamepadOutput(
            scope,
            GamepadManager(
                scope,
                appContext,
                ControllerRumble(controllerRepository, { activePlayers }, { rumbleStrengths.value })::play,
            ),
            privilegedAccess::acquire,
        )

    private val enableGamepad = EnableGamepadUseCase(gamepadRepository)
    private val disableGamepad = DisableGamepadUseCase(gamepadRepository)
    val pushGamepadState = PushGamepadStateUseCase(gamepadRepository)
    val onPlayerAssigned = OnPlayerAssignedUseCase(gamepadRepository)
    val onPlayerUnassigned = OnPlayerUnassignedUseCase(gamepadRepository)
    val observeGamepadStatus = ObserveGamepadStatusUseCase(gamepadRepository)

    val observeShizukuAvailability = ObserveShizukuAvailabilityUseCase(privilegedAccess)

    // --- Mouse ---
    private val mouseRepository: MouseRepository = MouseOutput(scope, appContext, privilegedAccess::acquire)
    val observeMouseEnabled = ObserveMouseEnabledUseCase(mouseRepository)

    // --- Keyboard ---
    private val keyboardRepository: KeyboardRepository = KeyboardOutput(scope, appContext, privilegedAccess::acquire)
    val observeKeyboardEnabled = ObserveKeyboardEnabledUseCase(keyboardRepository)

    val emulatorSetup = EmulatorSetup(
        appContext.packageManager,
        privilegedAccess::acquire,
        scope = scope,
        gamepadDevices = { edenGamepads(appContext) },
        gamepadControllerNumbers = { dolphinGamepadIds(appContext) },
        getControllerMapping = mapping.getControllerMapping,
        getRemoteMotion = mapping.getRemoteMotion,
        markSingleJoycons = mapping.edenSingleJoycons::marked,
    )

    val emulatorLauncher = EmulatorLauncher(appContext)
    val deviceScreens = DeviceScreens(appContext)

    // --- Output: what's being played picks the devices and the console mapped: docs/architecture.md#output ---
    private val playingRepository: PlayingRepository = PlayingDataStore(appContext, emulatorSetup::tabTarget)
    val observePlaying = ObservePlayingUseCase(playingRepository)
    val observeOutputOn = ObserveOutputOnUseCase(playingRepository)
    val setPlaying = SetPlayingUseCase(playingRepository)
    val setMotion = SetMotionUseCase(playingRepository)
    val setPad = SetPadUseCase(playingRepository)
    val selectEmulator = SelectEmulatorUseCase(playingRepository)
    private val startOutputs = StartOutputsUseCase(playingRepository)
    private val stopAllOutputs = StopOutputsUseCase(playingRepository)
    val emulatorTargets: Map<Playing, List<EmulatorTarget>> by lazy { Playing.entries.associateWith(emulatorSetup::targets) }

    private val playing = observePlaying().stateIn(scope, SharingStarted.Eagerly, PlayingSelection())
    private val outputOn = observeOutputOn()
    private val console: StateFlow<Console> = playing.map { it.playing.console }
        .stateIn(scope, SharingStarted.Eagerly, PlayingSelection().playing.console)
    private val runningConsoles: StateFlow<Set<Console>> = combine(console, outputOn) { console, on ->
        if (on) setOf(console) else emptySet()
    }.stateIn(scope, SharingStarted.Eagerly, emptySet())

    /** The mapping editor opens on what's being played. */
    fun consoleInView(): Console = console.value

    suspend fun configureEmulator(target: EmulatorTarget, players: List<PlayerState>, closeEmulator: Boolean) =
        playing.value.let { emulatorSetup.configure(target, it.playing, it.motion, players, closeEmulator) }

    // --- Device keys: Android, keyboard and mouse, from every running tab's mapping ---
    private val activeBodies = MutableStateFlow(emptyList<PlayerBody>())
    private val observeAndroidKeyBindings = ObserveKeyBindingsUseCase(mapping.observeControllerMapping, mapping.observeWiiController) { entries, _, _ ->
        entries.androidKeyBindings()
    }
    private val observeKeyboardKeyBindings = ObserveKeyBindingsUseCase(mapping.observeControllerMapping, mapping.observeWiiController) { entries, side, sideways ->
        entries.keyboardKeyBindings(side, sideways)
    }
    private val observeMouseActionBindings = ObserveKeyBindingsUseCase(mapping.observeControllerMapping, mapping.observeWiiController) { entries, side, sideways ->
        entries.mouseActionBindings(side, sideways)
    }
    private val deviceKeysPause = DeviceKeysPause()
    val setDeviceKeysPaused = SetDeviceKeysPausedUseCase(deviceKeysPause)
    val confirmPress = ConfirmPressUseCase(ControllerPressFeedback(controllerRepository))
    private val deviceKeysActing = combine(outputOn, deviceKeysPause.paused) { on, paused -> on && !paused }.stateIn(scope, SharingStarted.Eagerly, false)
    private val androidBindings = bindingsFor(observeAndroidKeyBindings)
    private val keyboardBindings = bindingsFor(observeKeyboardKeyBindings)
    private val mouseBindings = bindingsFor(observeMouseActionBindings)
    private val observeJoyconMouseSetups = ObserveJoyconMouseSetupsUseCase(mapping.observeControllerMapping)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val mouseSetups: StateFlow<Map<PlayerNumber, JoyconMouseSetup>> = combine(runningConsoles, activeBodies, ::Pair)
        .flatMapLatest { (consoles, bodies) -> observeJoyconMouseSetups(consoles, bodies) }
        .stateIn(scope, SharingStarted.Eagerly, emptyMap())
    private val mouseUsers: StateFlow<Set<PlayerNumber>> = mouseSetups.map { it.keys }
        .stateIn(scope, SharingStarted.Eagerly, emptySet())
    private val observeMouseModeCombos = ObserveKeyBindingsUseCase(mapping.observeControllerMapping, mapping.observeWiiController) { entries, side, sideways ->
        entries.mouseModeCombos(side, sideways)
    }

    // Every layout binds a combo, so only a player using the mouse can toggle it.
    private val mouseModeCombos: StateFlow<Map<PlayerNumber, KeyBindings<HoldCombo>>> =
        combine(bindingsFor(observeMouseModeCombos), mouseUsers) { combos, users ->
            combos.filterKeys { it in users }
        }.stateIn(scope, SharingStarted.Eagerly, emptyMap())
    private val mouseRouting = MouseRouting(
        setups = mouseSetups,
        console = console,
        acting = deviceKeysActing,
        actionBindings = mouseBindings,
        comboBindings = mouseModeCombos,
        enabled = mouseRepository.enabled,
        nowMs = SystemClock::uptimeMillis,
        confirmPress = { confirmPress(it) },
        push = PushMouseFrameUseCase(mouseRepository)::invoke,
    )
    val mouseModeStatus: StateFlow<MouseModeStatus> = mouseRouting.status

    private val observeAndroidPadLayouts = ObserveAndroidPadLayoutsUseCase(mapping.observeControllerMapping)
    private val observeUnreadHome = ObserveUnreadHomeUseCase(mapping.observeControllerMapping)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val unreadHome: StateFlow<UnreadHome> = combine(console, activeBodies, ::Pair)
        .flatMapLatest { (console, bodies) -> observeUnreadHome(console, bodies) }
        .stateIn(scope, SharingStarted.Eagerly, UnreadHome.NONE)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val androidPadLayouts: StateFlow<Map<PlayerNumber, AndroidPadLayout>> = combine(console, activeBodies, ::Pair)
        .flatMapLatest { (console, bodies) -> observeAndroidPadLayouts(console, bodies) }
        .stateIn(scope, SharingStarted.Eagerly, emptyMap())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val rumbleStrengths: StateFlow<Map<PlayerNumber, Int>> = combine(console, activeBodies, ::Pair)
        .flatMapLatest { (console, bodies) -> mapping.observeRumbleStrengths(console, bodies) }
        .stateIn(scope, SharingStarted.Eagerly, emptyMap())

    private val androidKeyRouter = AndroidKeyRouter(
        bindings = OutputBindings(deviceKeysActing, androidBindings),
        padEnabled = gamepadRepository.enabled,
        keyboardEnabled = keyboardRepository.enabled,
        pressKey = ShellAndroidKeyPresser(scope, privilegedAccess::readyShell)::press,
    )
    private val keyboardKeyRouter = HeldKeyRouter(OutputBindings(deviceKeysActing, keyboardBindings)) { held ->
        copy(keyboard = keyboard.copy(keys = held))
    }
    private val pushKeyboardFrame = PushKeyboardFrameUseCase(keyboardRepository)

    val mappedKeys: StateFlow<Set<DeviceKeyKind>> =
        combine(androidBindings, keyboardBindings, mouseUsers) { android, keyboard, mouseUsers ->
            buildSet {
                if (mouseUsers.isNotEmpty()) add(DeviceKeyKind.MOUSE)
                if (keyboard.anyBound()) add(DeviceKeyKind.KEYBOARD)
                if (android.anyBound()) add(DeviceKeyKind.ANDROID)
            }
        }.stateIn(scope, SharingStarted.Eagerly, emptySet())

    private val mappedDevices = mappedKeys.map(OutputPlan::devicesFor)
    val plannedDevices: StateFlow<Set<OutputDevice>> =
        combine(playing, outputOn, observeShizukuAvailability(), mappedDevices) { selection, on, shizuku, mapped ->
            if (on) OutputPlan.devices(selection.playing, selection.motion, selection.pad, shizuku, mapped) else emptySet()
        }.stateIn(scope, SharingStarted.Eagerly, emptySet())

    private fun Map<PlayerNumber, KeyBindings<*>>.anyBound() = values.any { it.sources.isNotEmpty() }
    private val hasActivePlayers = MutableStateFlow(false)
    @Volatile private var activePlayers = emptyList<PlayerState>()

    private fun GamepadFrame.forGame(): GamepadFrame {
        val marked = mapping.edenSingleJoycons.markedFor(console.value, state)
        return unreadHome.value.withheldFrom(copy(state = marked, remapped = androidPadLayouts.value[marked.player]?.padFor(marked)))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <K> bindingsFor(observe: ObserveKeyBindingsUseCase<K>): StateFlow<Map<PlayerNumber, KeyBindings<K>>> =
        combine(runningConsoles, activeBodies, ::Pair)
            .flatMapLatest { (consoles, bodies) -> observe(consoles, bodies) }
            .stateIn(scope, SharingStarted.Eagerly, emptyMap())

    // --- Session (cross-feature coordinator) ---
    private val sessionCoordinator = SessionCoordinator(
        scope = scope,
        controllers = controllerRepository,
        assignments = assignmentRepository,
        resolver = PlayerStateResolver(evictConflicting = assignmentRepository::unassign),
        comboDetector = ComboAssignmentDetector(),
        onState = { state ->
            activeBodies.value = state.activePlayers.mapNotNull { it.body() }
            activePlayers = state.activePlayers
            hasActivePlayers.value = state.activePlayers.isNotEmpty()
            deviceKeysPause.onFrame(state.activePlayers)
            val routed = androidKeyRouter.route(state)
                .let { keyboardKeyRouter.route(state, it) }
                .let { mouseRouting.route(state, it) }
            pushKeyboardFrame(routed.keyboard)
            pushGamepadState(routed.gamepad.map { it.forGame() })
            pushDsuPadData(routed.dsu.map { mapping.edenSingleJoycons.markedFor(console.value, it) })
        },
        onPlayerAssigned = { onPlayerAssigned(it) },
        onPlayerUnassigned = { onPlayerUnassigned(it) },
    ).also { it.start() }

    private val outputActive = combine(observeDsuStatus(), observeGamepadStatus()) { dsu, gamepad ->
        dsu.enabled || gamepad.enabled
    }

    private val outputAutoStartPolicy = OutputAutoStartPolicy(scope, hasActivePlayers, startOutputs::invoke)
        .also { it.start() }

    private val outputDevicesPolicy = OutputDevicesPolicy(
        scope = scope,
        devices = plannedDevices,
        hasPlayers = hasActivePlayers,
        privilegedShellAvailable = observeShizukuAvailability(),
        setPad = { on -> if (on) enableGamepad(activePlayers) else disableGamepad() },
        setMotion = { on -> if (on) enableDsu() else disableDsu() },
    ).also { it.start() }

    private val fasterUpdatesPolicy = FasterUpdatesPolicy(
        scope = scope,
        outputActive = outputOn,
        fasterUpdates = settings.observeOutputSettings().map { it.fasterUpdates },
        setHighConnectionPriority = setHighConnectionPriority,
    ).also { it.start() }

    private val deviceMotionBlockPolicy = DeviceMotionBlockPolicy(
        scope = scope,
        outputActive = outputActive,
        blockDeviceMotion = settings.observeOutputSettings().map { it.blockDeviceMotion },
        privilegedShellAvailable = observeShizukuAvailability(),
        setDeviceMotionBlocked = SetDeviceMotionBlockedUseCase(EdenDeviceMotionBlocker(privilegedAccess::readyShell)),
    ).also { it.start() }

    private val mousePolicy = PrivilegedDevicePolicy(
        scope = scope,
        setting = plannedDevices.map { OutputDevice.MOUSE in it },
        privilegedShellAvailable = observeShizukuAvailability(),
        setEnabled = SetMouseEnabledUseCase(mouseRepository)::invoke,
    ).also { it.start() }

    private val keyboardPolicy = PrivilegedDevicePolicy(
        scope = scope,
        setting = plannedDevices.map { OutputDevice.KEYBOARD in it },
        privilegedShellAvailable = observeShizukuAvailability(),
        setEnabled = SetKeyboardEnabledUseCase(keyboardRepository)::invoke,
    ).also { it.start() }

    private val keyboardDeclarationPolicy = KeyboardDeclarationPolicy(
        scope = scope,
        bound = keyboardBindings.map { bindings -> bindings.values.flatMapTo(mutableSetOf()) { it.sources.keys } },
        declare = DeclareKeyboardKeysUseCase(keyboardRepository)::invoke,
    ).also { it.start() }

    private val alerts = AlertsContainer(
        appContext = appContext,
        scope = scope,
        session = sessionCoordinator.uiState,
        observeLowBatteryAlert = settings.observeLowBatteryAlert,
        observeConnectionLossNotification = settings.observeConnectionLossNotification,
        controllerRepository = controllerRepository,
    )

    val observeSession = ObserveSessionUseCase(sessionCoordinator)
    val assignController = AssignControllerUseCase(sessionCoordinator)
    val unassignController = UnassignControllerUseCase(sessionCoordinator)
    val setControllerType = SetControllerTypeUseCase(sessionCoordinator)

    val scanReadiness = ScanReadiness(appContext)

    val homeWidgetState: StateFlow<HomeWidgetState> = HomeWidgetStateSource(
        session = observeSession(),
        playing = playing,
        emulatorFor = { emulatorTargets[it.playing].orEmpty().selected(it.emulatorId) },
        shizukuAvailable = observeShizukuAvailability(),
        blocker = scanReadiness.observe(),
        observeGlobalMapping = mapping.observeGlobalMapping::invoke,
    ).observe().stateIn(scope, SharingStarted.Eagerly, HomeWidgetState())

    private val homeWidgetRefreshPolicy = HomeWidgetRefreshPolicy(scope, homeWidgetState) {
        HomeWidget().updateAll(appContext)
    }.also { it.start() }

    /** Switches the card off, and the pad and DSU with it at once, not when the policy next runs. */
    fun stopOutputs() {
        stopAllOutputs()
        disableGamepad()
        disableDsu()
    }

    fun disconnectAll() {
        stopOutputs()
        assignmentRepository.unassignAll()
        controllerRepository.disconnectAll()
    }
}
