package com.joegec.joycon2android

import android.content.Context
import android.os.SystemClock
import androidx.glance.appwidget.updateAll
import com.joegec.joycon2android.assignment.AssignmentRepository
import com.joegec.joycon2android.assignment.ComboAssignmentDetector
import com.joegec.joycon2android.assignment.PlayerAssignmentManager
import com.joegec.joycon2android.assignment.PlayerStateResolver
import com.joegec.joycon2android.androidkeys.DeviceKeysRouting
import com.joegec.joycon2android.androidkeys.ShellOutput
import com.joegec.joycon2android.androidkeys.VoiceTypingAvailability
import com.joegec.joycon2android.ble.ScanReadiness
import com.joegec.joycon2android.buttonmapping.ConfirmPressUseCase
import com.joegec.joycon2android.buttonmapping.Console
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
import com.joegec.joycon2android.container.TvHomeContainer
import com.joegec.joycon2android.container.TvPointerContainer
import com.joegec.joycon2android.dsu.DisableDsuUseCase
import com.joegec.joycon2android.dsu.DsuRepository
import com.joegec.joycon2android.dsu.DsuServer
import com.joegec.joycon2android.dsu.EnableDsuUseCase
import com.joegec.joycon2android.dsu.ObserveDsuStatusUseCase
import com.joegec.joycon2android.dsu.PushDsuPadDataUseCase
import com.joegec.joycon2android.emulator.DeviceScreens
import com.joegec.joycon2android.frames.ActivePlayers
import com.joegec.joycon2android.frames.ChordFrames
import com.joegec.joycon2android.frames.GameFrames
import com.joegec.joycon2android.frames.SessionFrames
import com.joegec.joycon2android.frames.UprightJoycons
import com.joegec.joycon2android.emulator.EdenDeviceMotionBlocker
import com.joegec.joycon2android.emulator.EmulatorLauncher
import com.joegec.joycon2android.emulator.EmulatorSetup
import com.joegec.joycon2android.emulator.dolphinGamepadIds
import com.joegec.joycon2android.emulator.edenGamepads
import com.joegec.joycon2android.gamepad.DisableGamepadUseCase
import com.joegec.joycon2android.gamepad.EnableGamepadUseCase
import com.joegec.joycon2android.gamepad.GamepadManager
import com.joegec.joycon2android.gamepad.GamepadOutput
import com.joegec.joycon2android.gamepad.GamepadRepository
import com.joegec.joycon2android.gamepad.ObserveGamepadStatusUseCase
import com.joegec.joycon2android.gamepad.ObserveShizukuAvailabilityUseCase
import com.joegec.joycon2android.gamepad.OnPlayerAssignedUseCase
import com.joegec.joycon2android.gamepad.OnPlayerUnassignedUseCase
import com.joegec.joycon2android.gamepad.PushGamepadStateUseCase
import com.joegec.joycon2android.gamepad.keyboard.KeyboardOutput
import com.joegec.joycon2android.gamepad.keyboard.KeyboardRepository
import com.joegec.joycon2android.gamepad.keyboard.ObserveKeyboardEnabledUseCase
import com.joegec.joycon2android.gamepad.keyboard.SetKeyboardEnabledUseCase
import com.joegec.joycon2android.gamepad.mouse.MouseOutput
import com.joegec.joycon2android.gamepad.mouse.MouseRepository
import com.joegec.joycon2android.gamepad.mouse.ObserveMouseEnabledUseCase
import com.joegec.joycon2android.gamepad.mouse.SetMouseEnabledUseCase
import com.joegec.joycon2android.gamepad.privileged.PrivilegedAccess
import com.joegec.joycon2android.model.PlayerState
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
import com.joegec.joycon2android.output.selected
import com.joegec.joycon2android.session.AssignControllerUseCase
import com.joegec.joycon2android.settings.SetDeviceMotionBlockedUseCase
import com.joegec.joycon2android.tvpointer.PointingMouse
import com.joegec.joycon2android.session.ObserveSessionUseCase
import com.joegec.joycon2android.session.SessionCoordinator
import com.joegec.joycon2android.session.SetControllerTypeUseCase
import com.joegec.joycon2android.session.UnassignControllerUseCase
import com.joegec.joycon2android.widget.HomeWidget
import com.joegec.joycon2android.widget.HomeWidgetRefreshPolicy
import com.joegec.joycon2android.widget.HomeWidgetState
import com.joegec.joycon2android.widget.HomeWidgetStateSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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

    // --- DSU ---
    private val dsuRepository: DsuRepository = DsuServer(scope)
    private val enableDsu = EnableDsuUseCase(dsuRepository)
    private val disableDsu = DisableDsuUseCase(dsuRepository)
    private val pushDsuPadData = PushDsuPadDataUseCase(dsuRepository)
    val observeDsuStatus = ObserveDsuStatusUseCase(dsuRepository)

    // --- Assignment ---
    val assignmentRepository: AssignmentRepository = PlayerAssignmentManager()

    // --- Gamepad, mouse and keyboard, through privileged access ---
    private val privilegedAccess = PrivilegedAccess()
    private val gamepadRepository: GamepadRepository = GamepadOutput(
        scope,
        GamepadManager(scope, appContext, ControllerRumble(controllerRepository, { activePlayers.players }, { gameFrames.rumbleStrengths.value })::play),
        privilegedAccess::acquire,
    )
    private val enableGamepad = EnableGamepadUseCase(gamepadRepository)
    private val disableGamepad = DisableGamepadUseCase(gamepadRepository)
    private val pushGamepadState = PushGamepadStateUseCase(gamepadRepository)
    private val onPlayerAssigned = OnPlayerAssignedUseCase(gamepadRepository)
    private val onPlayerUnassigned = OnPlayerUnassignedUseCase(gamepadRepository)
    val observeGamepadStatus = ObserveGamepadStatusUseCase(gamepadRepository)
    val observeShizukuAvailability = ObserveShizukuAvailabilityUseCase(privilegedAccess)
    val support = SupportContainer(appContext, ShellOutput(privilegedAccess::readyShell)::invoke)

    private val pointingMouse = PointingMouse(MouseOutput(scope, appContext, privilegedAccess::acquire), SystemClock::uptimeMillis)
    private val mouseRepository: MouseRepository = pointingMouse
    val observeMouseEnabled = ObserveMouseEnabledUseCase(mouseRepository)
    private val keyboardRepository: KeyboardRepository = KeyboardOutput(scope, appContext, privilegedAccess::acquire)
    val observeKeyboardEnabled = ObserveKeyboardEnabledUseCase(keyboardRepository)

    // --- Emulators ---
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
    val voiceTypingAvailability = VoiceTypingAvailability(appContext.packageManager)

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

    // --- Each frame: device keys first, then what the game's mapping does to the rest ---
    private val activePlayers = ActivePlayers()
    val confirmPress = ConfirmPressUseCase(ControllerPressFeedback(controllerRepository))

    private val tvHome = TvHomeContainer(
        appContext = appContext,
        scope = scope,
        privilegedShellAvailable = observeShizukuAvailability(),
        runShell = ShellOutput(privilegedAccess::readyShell)::invoke,
    )

    val deviceKeys = DeviceKeysRouting(
        scope = scope,
        observeControllerMapping = mapping.observeControllerMapping,
        observeHeldSideways = mapping.observeHeldSideways,
        console = console,
        runningConsoles = runningConsoles,
        outputOn = outputOn,
        activeBodies = activePlayers.bodies,
        confirmPress = confirmPress,
        padEnabled = gamepadRepository.enabled,
        keyboardRepository = keyboardRepository,
        mouseRepository = mouseRepository,
        readyShell = privilegedAccess::readyShell,
        onHome = tvHome::onHome,
        nowMs = SystemClock::uptimeMillis,
    )
    private val uprightJoycons = UprightJoycons(
        scope = scope,
        observeHeldSideways = mapping.observeHeldSideways,
        console = console,
        activeBodies = activePlayers.bodies,
    )
    private val gameFrames = GameFrames(
        scope = scope,
        console = console,
        activeBodies = activePlayers.bodies,
        observeControllerMapping = mapping.observeControllerMapping,
        observeRumbleStrengths = mapping.observeRumbleStrengths,
        observeHeldSideways = mapping.observeHeldSideways,
        observeChords = mapping.observeChords,
        edenSingleJoycons = mapping.edenSingleJoycons,
        uprightJoycons = uprightJoycons,
    )
    private val sessionFrames = SessionFrames(
        activePlayers = activePlayers,
        markUpright = uprightJoycons::marked,
        resolveChords = ChordFrames(gameFrames.chords, SystemClock::uptimeMillis)::resolved,
        routeDeviceKeys = deviceKeys::route,
        forGame = gameFrames::forGame,
        forDsu = gameFrames::forDsu,
        pushGamepad = { pushGamepadState(it) },
        pushDsu = { pushDsuPadData(it) },
    )

    private val mappedDevices = deviceKeys.mappedKeys.map(OutputPlan::devicesFor)
    val plannedDevices: StateFlow<Set<OutputDevice>> =
        combine(playing, outputOn, observeShizukuAvailability(), mappedDevices) { selection, on, shizuku, mapped ->
            if (on) OutputPlan.devices(selection.playing, selection.motion, selection.pad, shizuku, mapped) else emptySet()
        }.stateIn(scope, SharingStarted.Eagerly, emptySet())

    // --- Session (cross-feature coordinator) ---
    private val sessionCoordinator = SessionCoordinator(
        scope = scope,
        controllers = controllerRepository,
        assignments = assignmentRepository,
        resolver = PlayerStateResolver(evictConflicting = assignmentRepository::unassign),
        comboDetector = ComboAssignmentDetector(),
        onState = sessionFrames::onState,
        onPlayerAssigned = { onPlayerAssigned(it) },
        onPlayerUnassigned = { onPlayerUnassigned(it) },
    ).also { it.start() }

    val observeSession = ObserveSessionUseCase(sessionCoordinator)
    val assignController = AssignControllerUseCase(sessionCoordinator)
    val unassignController = UnassignControllerUseCase(sessionCoordinator)
    val setControllerType = SetControllerTypeUseCase(sessionCoordinator)

    // --- Policies: each starts on creation ---
    private val outputActive = combine(observeDsuStatus(), observeGamepadStatus()) { dsu, gamepad ->
        dsu.enabled || gamepad.enabled
    }

    private val outputAutoStartPolicy = OutputAutoStartPolicy(scope, activePlayers.any, startOutputs::invoke)
        .also { it.start() }

    private val outputDevicesPolicy = OutputDevicesPolicy(
        scope = scope,
        devices = plannedDevices,
        hasPlayers = activePlayers.any,
        privilegedShellAvailable = observeShizukuAvailability(),
        setPad = { on -> if (on) enableGamepad(activePlayers.players) else disableGamepad() },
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

    val tvPointer = TvPointerContainer(
        appContext = appContext,
        scope = scope,
        setting = settings.observeOutputSettings().map { it.pointerOnTv },
        privilegedShellAvailable = observeShizukuAvailability(),
        pointing = pointingMouse.pointing,
        runShell = ShellOutput(privilegedAccess::readyShell)::invoke,
    )

    private val alerts = AlertsContainer(
        appContext = appContext,
        scope = scope,
        session = sessionCoordinator.uiState,
        observeLowBatteryAlert = settings.observeLowBatteryAlert,
        observeConnectionLossNotification = settings.observeConnectionLossNotification,
        controllerRepository = controllerRepository,
    )

    // --- Home-screen widget ---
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
