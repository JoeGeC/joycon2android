package com.joegec.joycon2android

import com.joegec.joycon2android.buttonmapping.presentation.ControllerMappingViewModel
import com.joegec.joycon2android.output.presentation.OutputViewModel

fun AppContainer.controllerMappingViewModel() = ControllerMappingViewModel(
    mapping.observeGlobalMapping,
    mapping.observeSavedLayouts,
    mapping.applyMappingLayout,
    mapping.applyGlobalLayout,
    mapping.setControllerMapping,
    mapping.setWiiController,
    mapping.setGrip,
    mapping.setThrust,
    mapping.setSensitivity,
    mapping.setRumbleStrength,
    mapping.setProController,
    deviceKeys.setDeviceKeysPaused,
    confirmPress,
    mapping.saveCustomLayout,
    mapping.saveGlobalLayout,
    mapping.deleteCustomLayout,
    mapping.deleteGlobalLayout,
)

fun AppContainer.outputViewModel() = OutputViewModel(
    observePlaying,
    observeOutputOn,
    setPlaying,
    selectEmulator,
    setMotion,
    setPad,
    emulators = emulatorTargets,
    configure = ::configureEmulator,
)
