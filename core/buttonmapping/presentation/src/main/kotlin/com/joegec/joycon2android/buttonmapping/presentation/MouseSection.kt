package com.joegec.joycon2android.buttonmapping.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.JOYCON_MOUSE_KEY
import com.joegec.joycon2android.buttonmapping.MOUSE_MODE_KEY
import com.joegec.joycon2android.buttonmapping.MOUSE_TOGGLE_HOLD_KEY
import com.joegec.joycon2android.buttonmapping.POINTER_CONTROL_KEY
import com.joegec.joycon2android.buttonmapping.POINTER_SPEED_KEY
import com.joegec.joycon2android.buttonmapping.POINTER_STICK_KEY
import com.joegec.joycon2android.buttonmapping.PointerControl
import com.joegec.joycon2android.buttonmapping.joyconMouse
import com.joegec.joycon2android.buttonmapping.joyconMouseEntry
import com.joegec.joycon2android.buttonmapping.pointerControl
import com.joegec.joycon2android.buttonmapping.pointerControlEntry
import com.joegec.joycon2android.buttonmapping.pointerSpeedEntry
import com.joegec.joycon2android.buttonmapping.pointerSpeedPercent
import com.joegec.joycon2android.buttonmapping.resolve
import com.joegec.joycon2android.buttonmapping.targetKey
import com.joegec.joycon2android.core.buttonmapping.presentation.R
import com.joegec.joycon2android.model.MouseAction
import com.joegec.joycon2android.ui.components.SettingSwitch
import com.joegec.joycon2android.ui.components.SettingWarning
import com.joegec.joycon2android.ui.theme.Dimens
import com.joegec.joycon2android.ui.theme.TextTitle
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier

/** Its switch brings up the mouse for this player; the rest shows only while it's on: docs/virtual-gamepad.md#mouse */
@Composable
internal fun MouseSection(
    console: Console,
    targets: List<Pair<String, String>>,
    state: PlayerMappingUiState,
    controller: LiveController,
    actions: MappingActions,
    warnings: List<String>,
    pointerControls: Set<PointerControl>,
) {
    val on = state.mapping.joyconMouse(console)
    val control = pointerControls.resolve(state.mapping.pointerControl)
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
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.elementSpacing)) {
                warnings.forEach { SettingWarning(it) }
                PointerControlChoice(
                    options = PointerControl.entries.filter { it in pointerControls },
                    selected = control,
                    changed = POINTER_CONTROL_KEY in state.changes.targets,
                ) { actions.setMapping(state.body, POINTER_CONTROL_KEY, pointerControlEntry(it)) }
                if (control != PointerControl.DESK) {
                    val description = if (control == PointerControl.MOTION) R.string.mouse_pointer_speed_motion_description
                        else R.string.mouse_pointer_speed_description
                    PointerSpeedSlider(state.mapping.pointerSpeedPercent, POINTER_SPEED_KEY in state.changes.targets, stringResource(description)) {
                        actions.setMapping(state.body, POINTER_SPEED_KEY, pointerSpeedEntry(it))
                    }
                }
                if (control == PointerControl.STICK && !state.body.side.isLone) PointerStickRow(state, actions)
                val sources = MappingOptions.sources(state.body.side, MappingSection.MOUSE)
                targets.filter { (key, _) -> HOLD_CONTROLS[key]?.let { it == control } ?: true }
                    .forEach { (key, label) -> BindingRow(label, key, sources, state, controller, actions) }
                MouseModeRow(sources, state, controller, actions)
            }
        }
    }
}

// Each hold acts only in its control's mode.
private val HOLD_CONTROLS = mapOf(
    MouseAction.SCROLL_HOLD.targetKey to PointerControl.STICK,
    MouseAction.PAUSE_HOLD.targetKey to PointerControl.MOTION,
)
private val MOUSE_SETTING_KEYS = setOf(MOUSE_MODE_KEY, MOUSE_TOGGLE_HOLD_KEY, POINTER_CONTROL_KEY, POINTER_SPEED_KEY, POINTER_STICK_KEY)
