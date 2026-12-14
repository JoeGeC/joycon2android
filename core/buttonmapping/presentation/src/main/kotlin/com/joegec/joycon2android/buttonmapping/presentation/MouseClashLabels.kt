package com.joegec.joycon2android.buttonmapping.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.MouseClash
import com.joegec.joycon2android.buttonmapping.POINTER_STICK_KEY
import com.joegec.joycon2android.buttonmapping.PointerControl
import com.joegec.joycon2android.buttonmapping.joyconMouse
import com.joegec.joycon2android.buttonmapping.mouseClashes
import com.joegec.joycon2android.buttonmapping.pointerControl
import com.joegec.joycon2android.buttonmapping.resolve
import com.joegec.joycon2android.buttonmapping.targetKey
import com.joegec.joycon2android.core.buttonmapping.presentation.R
import com.joegec.joycon2android.model.MouseAction

/** Each clashing row's target key, with what it clashes with: docs/virtual-gamepad.md#clashes */
@Composable
internal fun mouseClashMessages(console: Console, state: PlayerMappingUiState, pointerControls: Set<PointerControl>): Map<String, String> {
    if (!state.mapping.joyconMouse(console)) return emptyMap()
    val control = pointerControls.resolve(state.mapping.pointerControl)
    val clashes = state.mapping.mouseClashes(state.body.side, control)
    if (clashes.isEmpty()) return emptyMap()
    val targets = CLASH_SECTIONS.flatMap { section ->
        MappingOptions.targets(console, section, state.body.side, state.singleJoycon, state.classicController)
    }.toMap()
    val sources = MappingOptions.sources(state.body.side, MappingSection.MOUSE).toMap()
    return buildMap {
        clashes.forEach { clash ->
            val others = clash.others.map { targets[it] ?: it }.joinToString(", ")
            when (clash) {
                is MouseClash.PointerStick -> {
                    val stick = clash.stick.label()
                    put(POINTER_STICK_KEY, stringResource(R.string.mouse_clash_presses, stick, others))
                    clash.others.forEach { put(it, stringResource(R.string.mouse_clash_points, stick)) }
                }
                is MouseClash.Hold -> {
                    val hold = clash.sourceIds.map { sources[it] ?: it }.joinToString(", ")
                    put(clash.action.targetKey, stringResource(R.string.mouse_clash_presses, hold, others))
                    val held = holdMessage(clash.action, hold)
                    clash.others.forEach { putIfAbsent(it, held) }
                }
            }
        }
    }
}

@Composable
private fun holdMessage(action: MouseAction, hold: String): String =
    if (action == MouseAction.PAUSE_HOLD) stringResource(R.string.mouse_clash_pauses, hold)
    else stringResource(R.string.mouse_clash_scrolls, hold)

private val CLASH_SECTIONS = listOf(MappingSection.ANDROID, MappingSection.KEYBOARD, MappingSection.MOUSE)
