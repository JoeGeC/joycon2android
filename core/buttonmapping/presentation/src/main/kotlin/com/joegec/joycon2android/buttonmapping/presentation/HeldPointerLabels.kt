package com.joegec.joycon2android.buttonmapping.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.joegec.joycon2android.buttonmapping.HeldPointer
import com.joegec.joycon2android.core.buttonmapping.presentation.R

@Composable
internal fun HeldPointer.label(): String = when (this) {
    HeldPointer.OFF -> stringResource(R.string.held_pointer_off)
    HeldPointer.STICK -> stringResource(R.string.held_pointer_stick)
    HeldPointer.MOTION -> stringResource(R.string.held_pointer_motion)
}

@Composable
internal fun HeldPointer.description(): String = when (this) {
    HeldPointer.OFF -> stringResource(R.string.held_pointer_off_description)
    HeldPointer.STICK -> stringResource(R.string.held_pointer_stick_description)
    HeldPointer.MOTION -> stringResource(R.string.held_pointer_motion_description)
}
