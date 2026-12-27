package com.joegec.joycon2android.buttonmapping.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.joegec.joycon2android.buttonmapping.MENU_CONTROLS_HOLD_KEY
import com.joegec.joycon2android.buttonmapping.MENU_CONTROLS_KEY
import com.joegec.joycon2android.buttonmapping.VOICE_TYPING_KEY
import com.joegec.joycon2android.buttonmapping.VOICE_TYPING_PACKAGE
import com.joegec.joycon2android.buttonmapping.menuControlsBound
import com.joegec.joycon2android.buttonmapping.menuControlsHoldMillis
import com.joegec.joycon2android.buttonmapping.toggleHoldEntry
import com.joegec.joycon2android.buttonmapping.voiceTypingBound
import com.joegec.joycon2android.core.buttonmapping.presentation.R
import com.joegec.joycon2android.ui.components.SettingWarning
import com.joegec.joycon2android.ui.components.WarningAction
import com.joegec.joycon2android.ui.theme.Dimens

@Composable
internal fun AndroidSection(
    targets: List<Pair<String, String>>,
    state: PlayerMappingUiState,
    controller: LiveController,
    actions: MappingActions,
    warnings: List<SectionWarning>,
    voiceTypingWarnings: List<SectionWarning>,
) {
    MappingSectionBox(MappingSection.ANDROID, changed = state.anyChanged(targets) || MENU_CONTROLS_HOLD_KEY in state.changes.targets, clashing = state.anyClashing(targets)) {
        SectionWarnings(warnings)
        val sources = MappingOptions.sources(state.body.side, MappingSection.ANDROID)
        targets.forEach { (key, label) ->
            when (key) {
                VOICE_TYPING_KEY -> VoiceTypingRow(label, sources, state, controller, actions, voiceTypingWarnings)
                MENU_CONTROLS_KEY -> MenuControlsRows(label, sources, state, controller, actions)
                else -> BindingRow(label, key, sources, state, controller, actions)
            }
        }
    }
}

/** docs/virtual-gamepad.md#menu-controls */
@Composable
private fun MenuControlsRows(
    label: String,
    sources: List<Pair<String, String>>,
    state: PlayerMappingUiState,
    controller: LiveController,
    actions: MappingActions,
) {
    HoldComboRow(label, MENU_CONTROLS_KEY, sources, state, controller, actions, stringResource(R.string.menu_controls_description))
    if (state.mapping.menuControlsBound) {
        ToggleHoldSlider(state.mapping.menuControlsHoldMillis, MENU_CONTROLS_HOLD_KEY in state.changes.targets) {
            actions.setMapping(state.body, MENU_CONTROLS_HOLD_KEY, toggleHoldEntry(it))
        }
    }
}

@Composable
private fun VoiceTypingRow(
    label: String,
    sources: List<Pair<String, String>>,
    state: PlayerMappingUiState,
    controller: LiveController,
    actions: MappingActions,
    warnings: List<SectionWarning>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.elementSpacing)) {
        BindingRow(label, VOICE_TYPING_KEY, sources, state, controller, actions, stringResource(R.string.voice_typing_description))
        if (state.mapping.voiceTypingBound) warnings.forEach { SettingWarning(it.text, it.action) }
    }
}

@Composable
internal fun voiceTypingWarnings(warnings: DeviceKeyWarnings): List<SectionWarning> = buildList {
    if (warnings.voiceTypingNeedsShizuku) add(SectionWarning(stringResource(R.string.voice_typing_needs_shizuku)))
    if (warnings.voiceTypingMissing) {
        val getIt = WarningAction(stringResource(R.string.voice_typing_get), rememberPlayStoreLink(VOICE_TYPING_PACKAGE))
        add(SectionWarning(stringResource(R.string.voice_typing_missing), getIt))
    }
}
