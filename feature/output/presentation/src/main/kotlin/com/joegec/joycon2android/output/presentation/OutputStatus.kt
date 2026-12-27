package com.joegec.joycon2android.output.presentation

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.joegec.joycon2android.model.PlayerNumber
import com.joegec.joycon2android.output.OutputDevice

/** docs/DESIGN.md#output-card */
@Composable
internal fun outputStatus(state: OutputCardState): String {
    if (!state.on) return stringResource(R.string.output_status_off)
    val live = STATUS_ORDER.filter { it in state.liveDevices }
    if (live.isEmpty()) return stringResource(R.string.output_status_starting)
    val status = stringResource(R.string.output_status_on_for, live.map { it.label() }.joinToString(", "))
        .withPlayers(R.string.output_status_menu_controls, state.menuPlayers)
    if (OutputDevice.MOUSE !in state.liveDevices) return status
    return status
        .withPlayers(R.string.output_status_mouse_on, state.mouseOnPlayers)
        .withPlayers(R.string.output_status_mouse_off, state.mouseOffPlayers)
        .withPlayers(R.string.output_status_mouse_stick, state.mouseStickPlayers)
        .withPlayers(R.string.output_status_mouse_motion, state.mouseMotionPlayers)
}

@Composable
private fun String.withPlayers(@StringRes format: Int, players: Set<PlayerNumber>): String {
    if (players.isEmpty()) return this
    val names = players.sortedBy { it.index }.map { stringResource(R.string.player_label, it.index) }.joinToString(", ")
    return stringResource(format, this, names)
}

private val STATUS_ORDER = listOf(OutputDevice.PAD, OutputDevice.MOTION, OutputDevice.MOUSE, OutputDevice.KEYBOARD)
