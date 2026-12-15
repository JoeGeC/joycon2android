package com.joegec.joycon2android.buttonmapping.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.DESK_MOUSE_KEY
import com.joegec.joycon2android.buttonmapping.HELD_POINTER_KEY
import com.joegec.joycon2android.buttonmapping.HeldPointer
import com.joegec.joycon2android.buttonmapping.JOYCON_MOUSE_KEY
import com.joegec.joycon2android.buttonmapping.MOUSE_MODE_KEY
import com.joegec.joycon2android.buttonmapping.MOUSE_TOGGLE_HOLD_KEY
import com.joegec.joycon2android.buttonmapping.POINTER_SPEED_KEY
import com.joegec.joycon2android.buttonmapping.POINTER_STICK_KEY
import com.joegec.joycon2android.buttonmapping.POINTER_SWITCH_KEY
import com.joegec.joycon2android.buttonmapping.PointerOptions
import com.joegec.joycon2android.buttonmapping.deskMouse
import com.joegec.joycon2android.buttonmapping.deskMouseEntry
import com.joegec.joycon2android.buttonmapping.heldPointer
import com.joegec.joycon2android.buttonmapping.joyconMouse
import com.joegec.joycon2android.buttonmapping.joyconMouseEntry
import com.joegec.joycon2android.buttonmapping.mouseToggleHoldEntry
import com.joegec.joycon2android.buttonmapping.mouseToggleHoldMillis
import com.joegec.joycon2android.buttonmapping.pointerSpeedEntry
import com.joegec.joycon2android.buttonmapping.pointerSpeedPercent
import com.joegec.joycon2android.buttonmapping.targetKey
import com.joegec.joycon2android.core.buttonmapping.presentation.R
import com.joegec.joycon2android.model.MouseAction
import com.joegec.joycon2android.ui.components.SettingSwitch
import com.joegec.joycon2android.ui.components.SettingWarning
import com.joegec.joycon2android.ui.theme.Dimens
import com.joegec.joycon2android.ui.theme.TextTitle

/** Its switch brings up the mouse for this player; the rest shows only while it's on: docs/virtual-gamepad.md#mouse */
@Composable
internal fun MouseSection(
    console: Console,
    targets: List<Pair<String, String>>,
    state: PlayerMappingUiState,
    controller: LiveController,
    actions: MappingActions,
    warnings: List<String>,
    pointerOptions: PointerOptions,
) {
    val on = state.mapping.joyconMouse(console)
    val switchChanged = JOYCON_MOUSE_KEY in state.changes.targets
    val changed = switchChanged || state.changes.targets.any { it in MOUSE_SETTING_KEYS } || state.anyChanged(targets)
    MappingSectionBox(MappingSection.MOUSE, changed, clashing = state.anyClashing(targets) || POINTER_STICK_KEY in state.clashes) {
        SettingSwitch(
            title = stringResource(R.string.mouse_on),
            description = stringResource(R.string.mouse_on_description),
            checked = on,
            titleColor = changedColor(switchChanged, TextTitle),
            onCheckedChange = { actions.setMapping(state.body, JOYCON_MOUSE_KEY, joyconMouseEntry(console, it)) },
            modifier = Modifier.padding(bottom = Dimens.mappingSwitchBottomPadding),
        )
        AnimatedVisibility(
            visible = on,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            MouseSettings(targets, state, controller, actions, warnings, pointerOptions)
        }
    }
}

@Composable
private fun MouseSettings(
    targets: List<Pair<String, String>>,
    state: PlayerMappingUiState,
    controller: LiveController,
    actions: MappingActions,
    warnings: List<String>,
    pointerOptions: PointerOptions,
) {
    val held = pointerOptions.resolve(state.mapping.heldPointer)
    val desk = pointerOptions.desk && state.mapping.deskMouse
    Column(
        Modifier.padding(top = Dimens.mappingSwitchBottomPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.elementSpacing),
    ) {
        warnings.forEach { SettingWarning(it) }
        if (pointerOptions.desk) DeskMouseSwitch(state, actions)
        HeldPointerChoice(
            options = HeldPointer.entries.filter { it in pointerOptions.held },
            selected = held,
            changed = HELD_POINTER_KEY in state.changes.targets,
        ) { actions.setMapping(state.body, HELD_POINTER_KEY, pointerOptions.entryFor(it)) }
        if (held == HeldPointer.OFF && !desk) SettingWarning(stringResource(R.string.mouse_nothing_points))
        if (held != HeldPointer.OFF) HeldPointerSettings(held, state, actions)
        val sources = MappingOptions.sources(state.body.side, MappingSection.MOUSE)
        targets.filter { (key, _) -> HOLD_POINTERS[key]?.let { it == held } ?: true }
            .forEach { (key, label) -> BindingRow(label, key, sources, state, controller, actions) }
        if (held != HeldPointer.OFF || desk) {
            MouseCombos(sources, state, controller, actions, canSwitch = held != HeldPointer.OFF && pointerOptions.canSwitch)
        }
    }
}

@Composable
private fun DeskMouseSwitch(state: PlayerMappingUiState, actions: MappingActions) {
    SettingSwitch(
        title = stringResource(R.string.desk_mouse),
        description = stringResource(R.string.desk_mouse_description),
        checked = state.mapping.deskMouse,
        titleColor = changedColor(DESK_MOUSE_KEY in state.changes.targets, TextTitle),
        onCheckedChange = { actions.setMapping(state.body, DESK_MOUSE_KEY, deskMouseEntry(it)) },
        modifier = Modifier.padding(bottom = Dimens.mappingSwitchBottomPadding),
    )
}

@Composable
private fun HeldPointerSettings(held: HeldPointer, state: PlayerMappingUiState, actions: MappingActions) {
    val description = if (held == HeldPointer.MOTION) R.string.mouse_pointer_speed_motion_description
        else R.string.mouse_pointer_speed_description
    PointerSpeedSlider(state.mapping.pointerSpeedPercent, POINTER_SPEED_KEY in state.changes.targets, stringResource(description)) {
        actions.setMapping(state.body, POINTER_SPEED_KEY, pointerSpeedEntry(it))
    }
    if (held == HeldPointer.STICK && !state.body.side.isLone) PointerStickRow(state, actions)
}

@Composable
private fun MouseCombos(
    sources: List<Pair<String, String>>,
    state: PlayerMappingUiState,
    controller: LiveController,
    actions: MappingActions,
    canSwitch: Boolean,
) {
    MouseComboRow(stringResource(R.string.mouse_mode_target), MOUSE_MODE_KEY, sources, state, controller, actions)
    if (canSwitch) MouseComboRow(stringResource(R.string.mouse_switch_pointer_target), POINTER_SWITCH_KEY, sources, state, controller, actions)
    val anyBound = listOf(MOUSE_MODE_KEY, POINTER_SWITCH_KEY).any { state.mapping[it].orEmpty().isNotEmpty() }
    if (anyBound) {
        MouseToggleHoldSlider(state.mapping.mouseToggleHoldMillis, MOUSE_TOGGLE_HOLD_KEY in state.changes.targets) {
            actions.setMapping(state.body, MOUSE_TOGGLE_HOLD_KEY, mouseToggleHoldEntry(it))
        }
    }
}

// Each hold acts only for its held pointer.
private val HOLD_POINTERS = mapOf(
    MouseAction.SCROLL_HOLD.targetKey to HeldPointer.STICK,
    MouseAction.PAUSE_HOLD.targetKey to HeldPointer.MOTION,
)
private val MOUSE_SETTING_KEYS = setOf(
    MOUSE_MODE_KEY, MOUSE_TOGGLE_HOLD_KEY, HELD_POINTER_KEY, DESK_MOUSE_KEY, POINTER_SWITCH_KEY, POINTER_SPEED_KEY, POINTER_STICK_KEY,
)
