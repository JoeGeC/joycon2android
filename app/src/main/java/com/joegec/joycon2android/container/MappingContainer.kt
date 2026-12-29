package com.joegec.joycon2android.container

import android.content.Context
import com.joegec.joycon2android.buttonmapping.ApplyGlobalLayoutUseCase
import com.joegec.joycon2android.buttonmapping.ApplyMappingLayoutUseCase
import com.joegec.joycon2android.buttonmapping.ApplyPlayerMappingUseCase
import com.joegec.joycon2android.buttonmapping.ControllerMappingDataStore
import com.joegec.joycon2android.buttonmapping.ControllerMappingRepository
import com.joegec.joycon2android.buttonmapping.DeleteCustomLayoutUseCase
import com.joegec.joycon2android.buttonmapping.DeleteGlobalLayoutUseCase
import com.joegec.joycon2android.buttonmapping.GetEffectiveControllerMappingUseCase
import com.joegec.joycon2android.buttonmapping.GetRemoteMotionUseCase
import com.joegec.joycon2android.buttonmapping.GlobalLayoutDataStore
import com.joegec.joycon2android.buttonmapping.GlobalLayoutRepository
import com.joegec.joycon2android.buttonmapping.ObserveChordsUseCase
import com.joegec.joycon2android.buttonmapping.ObserveControllerMappingUseCase
import com.joegec.joycon2android.buttonmapping.ObserveGlobalMappingUseCase
import com.joegec.joycon2android.buttonmapping.ObserveHeldSidewaysUseCase
import com.joegec.joycon2android.buttonmapping.ObservePlayerMappingUseCase
import com.joegec.joycon2android.buttonmapping.ObserveRemoteMotionUseCase
import com.joegec.joycon2android.buttonmapping.ObserveRumbleStrengthsUseCase
import com.joegec.joycon2android.buttonmapping.ObserveSavedLayoutsUseCase
import com.joegec.joycon2android.buttonmapping.ObserveSensitivityUseCase
import com.joegec.joycon2android.buttonmapping.ObserveSingleJoyconBodiesUseCase
import com.joegec.joycon2android.buttonmapping.ObserveThrustUseCase
import com.joegec.joycon2android.buttonmapping.ObserveWiiControllerUseCase
import com.joegec.joycon2android.buttonmapping.SaveCustomLayoutUseCase
import com.joegec.joycon2android.buttonmapping.SaveGlobalLayoutUseCase
import com.joegec.joycon2android.buttonmapping.SavedLayoutDataStore
import com.joegec.joycon2android.buttonmapping.SavedLayoutRepository
import com.joegec.joycon2android.buttonmapping.SensitivityDataStore
import com.joegec.joycon2android.buttonmapping.SensitivityRepository
import com.joegec.joycon2android.buttonmapping.SetControllerMappingUseCase
import com.joegec.joycon2android.buttonmapping.SetGripUseCase
import com.joegec.joycon2android.buttonmapping.SetProControllerUseCase
import com.joegec.joycon2android.buttonmapping.SetRumbleStrengthUseCase
import com.joegec.joycon2android.buttonmapping.SetSensitivityUseCase
import com.joegec.joycon2android.buttonmapping.SetThrustUseCase
import com.joegec.joycon2android.buttonmapping.SetWiiControllerUseCase
import com.joegec.joycon2android.buttonmapping.ThrustDataStore
import com.joegec.joycon2android.buttonmapping.ThrustRepository
import com.joegec.joycon2android.buttonmapping.WiiControllerDataStore
import com.joegec.joycon2android.buttonmapping.WiiControllerRepository
import com.joegec.joycon2android.emulator.EdenSingleJoycons
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

/** Controller button mapping, shared by the gamepad and DSU. */
class MappingContainer(appContext: Context, scope: CoroutineScope) {

    private val controllerMappingRepository: ControllerMappingRepository = ControllerMappingDataStore(appContext)
    private val savedLayoutRepository: SavedLayoutRepository = SavedLayoutDataStore(appContext)
    private val globalLayoutRepository: GlobalLayoutRepository = GlobalLayoutDataStore(appContext)
    private val wiiControllerRepository: WiiControllerRepository = WiiControllerDataStore(appContext)
    private val thrustRepository: ThrustRepository = ThrustDataStore(appContext)
    private val sensitivityRepository: SensitivityRepository = SensitivityDataStore(appContext)

    val observeControllerMapping = ObserveControllerMappingUseCase(controllerMappingRepository)
    val observeRumbleStrengths = ObserveRumbleStrengthsUseCase(observeControllerMapping)
    private val observeWiiController = ObserveWiiControllerUseCase(wiiControllerRepository)
    val observeHeldSideways = ObserveHeldSidewaysUseCase(observeControllerMapping, observeWiiController)
    val observeChords = ObserveChordsUseCase(observeControllerMapping, observeWiiController)
    private val observeRemoteMotion = ObserveRemoteMotionUseCase(
        observeWiiController,
        ObserveThrustUseCase(thrustRepository),
        ObserveSensitivityUseCase(sensitivityRepository),
    )
    private val observePlayerMapping =
        ObservePlayerMappingUseCase(observeControllerMapping, observeRemoteMotion, savedLayoutRepository)
    private val applyPlayerMapping =
        ApplyPlayerMappingUseCase(controllerMappingRepository, wiiControllerRepository, thrustRepository, sensitivityRepository)

    val observeGlobalMapping = ObserveGlobalMappingUseCase(observePlayerMapping, globalLayoutRepository)
    val observeSavedLayouts = ObserveSavedLayoutsUseCase(savedLayoutRepository)
    val setControllerMapping = SetControllerMappingUseCase(controllerMappingRepository)
    val setWiiController = SetWiiControllerUseCase(wiiControllerRepository, observeControllerMapping, controllerMappingRepository)
    val setGrip = SetGripUseCase(observeControllerMapping, controllerMappingRepository)
    val setThrust = SetThrustUseCase(thrustRepository)
    val setSensitivity = SetSensitivityUseCase(sensitivityRepository)
    val setRumbleStrength = SetRumbleStrengthUseCase(controllerMappingRepository)
    val setProController = SetProControllerUseCase(observeControllerMapping, controllerMappingRepository)
    val applyMappingLayout = ApplyMappingLayoutUseCase(savedLayoutRepository, applyPlayerMapping)
    val applyGlobalLayout =
        ApplyGlobalLayoutUseCase(globalLayoutRepository, savedLayoutRepository, applyMappingLayout, applyPlayerMapping)
    val saveCustomLayout = SaveCustomLayoutUseCase(savedLayoutRepository, observePlayerMapping)
    val saveGlobalLayout = SaveGlobalLayoutUseCase(globalLayoutRepository, observePlayerMapping)
    val deleteCustomLayout = DeleteCustomLayoutUseCase(savedLayoutRepository)
    val deleteGlobalLayout = DeleteGlobalLayoutUseCase(globalLayoutRepository)

    val getControllerMapping = GetEffectiveControllerMappingUseCase(observeControllerMapping)
    val getRemoteMotion = GetRemoteMotionUseCase(observeRemoteMotion)

    val edenSingleJoycons = EdenSingleJoycons(
        ObserveSingleJoyconBodiesUseCase(observeControllerMapping)()
            .stateIn(scope, SharingStarted.Eagerly, ObserveSingleJoyconBodiesUseCase.LONE_BODIES.toSet()),
    )
}
