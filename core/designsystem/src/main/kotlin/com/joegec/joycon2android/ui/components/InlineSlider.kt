package com.joegec.joycon2android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import com.joegec.joycon2android.ui.theme.Dimens
import com.joegec.joycon2android.ui.theme.TextTitle
import kotlin.math.roundToInt

/** A slider with its value beside it, to sit in a row's input column; stored when let go, like [PercentSlider]. */
@Composable
fun InlineSlider(
    value: Int,
    range: IntRange,
    step: Int,
    valueLabel: @Composable (Int) -> String,
    onSetValue: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragged by remember(value) { mutableFloatStateOf(value.toFloat()) }
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(Dimens.elementSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Slider(
            modifier = Modifier
                .weight(1f)
                .reportsSliderTouch(LocalSliderTouch.current)
                .passesVerticalFocus(LocalFocusManager.current),
            value = dragged,
            onValueChange = { dragged = it },
            onValueChangeFinished = { onSetValue(dragged.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = (range.last - range.first) / step - 1,
            colors = settingSliderColors(),
        )
        Text(valueLabel(dragged.roundToInt()), color = TextTitle, style = MaterialTheme.typography.bodyMedium)
    }
}
