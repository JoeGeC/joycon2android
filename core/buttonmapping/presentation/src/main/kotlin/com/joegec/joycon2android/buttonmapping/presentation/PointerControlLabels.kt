package com.joegec.joycon2android.buttonmapping.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.joegec.joycon2android.buttonmapping.PointerControl
import com.joegec.joycon2android.core.buttonmapping.presentation.R

@Composable
internal fun PointerControl.label(): String = when (this) {
    PointerControl.DESK -> stringResource(R.string.pointer_control_desk)
    PointerControl.STICK -> stringResource(R.string.pointer_control_stick)
    PointerControl.MOTION -> stringResource(R.string.pointer_control_motion)
}

@Composable
internal fun PointerControl.description(): String = when (this) {
    PointerControl.DESK -> stringResource(R.string.pointer_control_desk_description)
    PointerControl.STICK -> stringResource(R.string.pointer_control_stick_description)
    PointerControl.MOTION -> stringResource(R.string.pointer_control_motion_description)
}
