package com.joegec.joycon2android.buttonmapping.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.joegec.joycon2android.buttonmapping.ApplyGlobalLayoutUseCase
import com.joegec.joycon2android.buttonmapping.ApplyMappingLayoutUseCase
import com.joegec.joycon2android.buttonmapping.ConfirmPressUseCase
import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.DeleteCustomLayoutUseCase
import com.joegec.joycon2android.buttonmapping.DeleteGlobalLayoutUseCase
import com.joegec.joycon2android.buttonmapping.Grip
import com.joegec.joycon2android.buttonmapping.ObserveGlobalMappingUseCase
import com.joegec.joycon2android.buttonmapping.ObserveSavedLayoutsUseCase
import com.joegec.joycon2android.buttonmapping.PlayerBody
import com.joegec.joycon2android.buttonmapping.SaveCustomLayoutUseCase
import com.joegec.joycon2android.buttonmapping.SaveGlobalLayoutUseCase
import com.joegec.joycon2android.buttonmapping.SetControllerMappingUseCase
import com.joegec.joycon2android.buttonmapping.SetDeviceKeysPausedUseCase
import com.joegec.joycon2android.buttonmapping.SetGripUseCase
import com.joegec.joycon2android.buttonmapping.SetProControllerUseCase
import com.joegec.joycon2android.buttonmapping.SetRumbleStrengthUseCase
import com.joegec.joycon2android.buttonmapping.SetSensitivityUseCase
import com.joegec.joycon2android.buttonmapping.SetThrustUseCase
import com.joegec.joycon2android.buttonmapping.SetWiiControllerUseCase
import com.joegec.joycon2android.buttonmapping.WiiController
import com.joegec.joycon2android.model.PlayerState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ControllerMappingViewModel(
    private val observeGlobalMapping: ObserveGlobalMappingUseCase,
    private val observeSavedLayouts: ObserveSavedLayoutsUseCase,
    private val applyMappingLayout: ApplyMappingLayoutUseCase,
    private val applyGlobalLayout: ApplyGlobalLayoutUseCase,
    private val setControllerMapping: SetControllerMappingUseCase,
    private val setWiiController: SetWiiControllerUseCase,
    private val setGrip: SetGripUseCase,
    private val setThrust: SetThrustUseCase,
    private val setSensitivity: SetSensitivityUseCase,
    private val setRumbleStrength: SetRumbleStrengthUseCase,
    private val setProController: SetProControllerUseCase,
    private val setDeviceKeysPaused: SetDeviceKeysPausedUseCase,
    private val confirmPress: ConfirmPressUseCase,
    private val saveCustomLayout: SaveCustomLayoutUseCase,
    private val saveGlobalLayout: SaveGlobalLayoutUseCase,
    private val deleteCustomLayout: DeleteCustomLayoutUseCase,
    private val deleteGlobalLayout: DeleteGlobalLayoutUseCase,
) : ViewModel() {

    private val editing = MutableStateFlow<MappingTarget?>(null)

    val uiState: StateFlow<ControllerMappingUiState?> = editing
        .flatMapLatest { target -> target?.let(::observe) ?: flowOf(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun edit(console: Console, bodies: List<PlayerBody>) {
        editing.value = MappingTarget(console, bodies)
    }

    fun selectLayout(body: PlayerBody, layoutId: String) = onTarget {
        applyMappingLayout(it.console, body, layoutId)
    }

    fun selectGlobalLayout(layoutId: String) = onTarget {
        applyGlobalLayout(it.console, it.bodies, layoutId)
    }

    fun setMapping(body: PlayerBody, targetKey: String, sourceId: String) = onTarget {
        setControllerMapping(it.console, body, targetKey, sourceId)
    }

    fun selectWiiController(body: PlayerBody, controller: WiiController) = onTarget {
        setWiiController(it.console, body, controller)
    }

    fun selectGrip(body: PlayerBody, grip: Grip) = onTarget { setGrip(it.console, body, grip) }

    fun setThrustEnabled(body: PlayerBody, enabled: Boolean) = onTarget {
        setThrust(it.console, body, enabled)
    }

    fun setSensitivityPercent(body: PlayerBody, percent: Int) = onTarget {
        setSensitivity(it.console, body, percent)
    }

    fun setRumblePercent(body: PlayerBody, percent: Int) = onTarget {
        setRumbleStrength(it.console, body, percent)
    }

    fun setProControllerEnabled(body: PlayerBody, enabled: Boolean) = onTarget {
        setProController(it.console, body, enabled)
    }

    fun pauseDeviceKeys(paused: Boolean) = setDeviceKeysPaused(paused)

    fun confirmPressOn(player: PlayerState) = confirmPress(player)

    /** Null means the whole session. */
    fun saveLayout(body: PlayerBody?, name: String) = onTarget { target ->
        if (body == null) saveGlobalLayout(target.console, target.bodies, name)
        else saveCustomLayout(target.console, body, name)
    }

    fun deleteLayout(layoutId: String, global: Boolean) = onTarget {
        if (global) deleteGlobalLayout(layoutId) else deleteCustomLayout(layoutId)
    }

    private fun observe(target: MappingTarget): Flow<ControllerMappingUiState> = combine(
        observeGlobalMapping(target.console, target.bodies),
        observeSavedLayouts(target.console),
    ) { mapping, saved -> controllerMappingUiState(target.console, mapping, saved) }

    /** Null with nothing being edited. */
    private fun onTarget(block: suspend (MappingTarget) -> Unit): Job? {
        val target = editing.value ?: return null
        return viewModelScope.launch { block(target) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

private data class MappingTarget(val console: Console, val bodies: List<PlayerBody>)
