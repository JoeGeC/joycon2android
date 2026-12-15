package com.joegec.joycon2android.buttonmapping.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.joegec.joycon2android.buttonmapping.TOGGLE_HOLD_RANGE_MILLIS
import com.joegec.joycon2android.buttonmapping.TOGGLE_HOLD_STEP_MILLIS
import com.joegec.joycon2android.core.buttonmapping.presentation.R
import com.joegec.joycon2android.ui.components.InlineSlider
import com.joegec.joycon2android.ui.theme.Dimens
import com.joegec.joycon2android.ui.theme.TextDim

/** Hangs under the combo rows, as the hold time of both. */
@Composable
internal fun MouseToggleHoldSlider(millis: Int, changed: Boolean, onSetMillis: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.elementSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Dimens.connectorIconGap), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.SubdirectoryArrowRight, contentDescription = null, tint = TextDim, modifier = Modifier.size(Dimens.iconSizeSmall))
            Text(stringResource(R.string.mouse_toggle_hold_target), color = changedColor(changed, TextDim))
        }
        InlineSlider(
            value = millis,
            range = TOGGLE_HOLD_RANGE_MILLIS,
            step = TOGGLE_HOLD_STEP_MILLIS,
            valueLabel = { if (it == 0) stringResource(R.string.mouse_toggle_tap) else stringResource(R.string.mouse_toggle_seconds, it / 1_000f) },
            onSetValue = onSetMillis,
            modifier = Modifier.weight(1f),
        )
    }
}
