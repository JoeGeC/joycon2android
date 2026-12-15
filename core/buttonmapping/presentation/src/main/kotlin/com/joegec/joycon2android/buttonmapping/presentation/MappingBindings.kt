package com.joegec.joycon2android.buttonmapping.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.PointerOptions
import com.joegec.joycon2android.buttonmapping.RUMBLE_PERCENT_KEY
import com.joegec.joycon2android.core.buttonmapping.presentation.R
import com.joegec.joycon2android.ui.theme.Dimens

@Composable
fun MappingBindings(
    console: Console,
    state: PlayerMappingUiState,
    controller: LiveController,
    actions: MappingActions,
    warnings: DeviceKeyWarnings = DeviceKeyWarnings(),
) {
    val pointerOptions = warnings.pointerOptionsOf(state.body)
    Sections(console, state.copy(clashes = mouseClashMessages(console, state, pointerOptions)), controller, actions, warnings, pointerOptions)
}

@Composable
private fun Sections(
    console: Console,
    state: PlayerMappingUiState,
    controller: LiveController,
    actions: MappingActions,
    warnings: DeviceKeyWarnings,
    pointerOptions: PointerOptions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.sectionSpacing)) {
        MappingSection.entries.forEach { section ->
            val targets = MappingOptions.targets(console, section, state.body.side, state.singleJoycon, state.classicController)
            when {
                section == MappingSection.RUMBLE ->
                    if (state.offersRumble) RumbleSection(console, state.rumblePercent, RUMBLE_PERCENT_KEY in state.changes.targets) { actions.setRumble(state.body, it) }
                section == MappingSection.MOTION ->
                    if (targets.isNotEmpty() || state.offersSensitivity) MotionSection(targets, state, controller, actions)
                targets.isEmpty() -> Unit
                section == MappingSection.MOUSE ->
                    MouseSection(console, targets, state, controller, actions, sectionWarnings(section, warnings), pointerOptions)
                section == MappingSection.ANDROID ->
                    AndroidSection(targets, state, controller, actions, sectionWarnings(section, warnings), voiceTypingWarnings(warnings))
                section == MappingSection.KEYBOARD ->
                    KeyboardBindingSection(targets, state, controller, actions, warnings.keyboardAndMouseNeedShizuku)
                else -> BindingSection(section, targets, state, controller, actions, sectionWarnings(section, warnings))
            }
        }
    }
}

@Composable
private fun BindingSection(
    section: MappingSection,
    targets: List<Pair<String, String>>,
    state: PlayerMappingUiState,
    controller: LiveController,
    actions: MappingActions,
    warnings: List<SectionWarning>,
) {
    MappingSectionBox(section, changed = state.anyChanged(targets), clashing = state.anyClashing(targets)) {
        SectionWarnings(warnings)
        val sources = MappingOptions.sources(state.body.side, section)
        targets.forEach { (key, label) -> BindingRow(label, key, sources, state, controller, actions) }
    }
}

@Composable
private fun sectionWarnings(
    section: MappingSection,
    warnings: DeviceKeyWarnings,
): List<SectionWarning> = buildList {
    when (section) {
        MappingSection.ANDROID -> if (warnings.androidNeedsShizuku) add(SectionWarning(stringResource(R.string.android_keys_need_shizuku)))
        MappingSection.MOUSE -> if (warnings.keyboardAndMouseNeedShizuku) add(SectionWarning(stringResource(R.string.mouse_needs_shizuku)))
        else -> Unit
    }
}
