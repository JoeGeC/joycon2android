package com.joegec.joycon2android.buttonmapping.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.joegec.joycon2android.buttonmapping.POINTER_SPEED_RANGE
import com.joegec.joycon2android.buttonmapping.POINTER_SPEED_STEP
import com.joegec.joycon2android.core.buttonmapping.presentation.R
import com.joegec.joycon2android.ui.components.PercentSlider
import com.joegec.joycon2android.ui.theme.TextTitle

@Composable
internal fun PointerSpeedSlider(percent: Int, changed: Boolean, onSetPercent: (Int) -> Unit) {
    PercentSlider(
        title = stringResource(R.string.mouse_pointer_speed),
        titleColor = changedColor(changed, TextTitle),
        description = stringResource(R.string.mouse_pointer_speed_description),
        percent = percent,
        range = POINTER_SPEED_RANGE,
        step = POINTER_SPEED_STEP,
        valueLabel = { stringResource(R.string.controller_mapping_percent_value, it) },
        onSetPercent = onSetPercent,
    )
}
