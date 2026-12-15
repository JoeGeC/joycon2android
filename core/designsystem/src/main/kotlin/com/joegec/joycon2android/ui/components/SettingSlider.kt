package com.joegec.joycon2android.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.joegec.joycon2android.ui.theme.Dimens
import com.joegec.joycon2android.ui.theme.TextDim
import com.joegec.joycon2android.ui.theme.TextTitle
import androidx.compose.ui.platform.LocalFocusManager

@Composable
fun SettingSlider(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    titleColor: Color = TextTitle,
    description: String? = null,
) {
    Column(modifier.fillMaxWidth()) {
        SliderHeader(title, valueLabel, titleColor)
        description?.let {
            Spacer(Modifier.height(Dimens.featureCardTitleGap))
            Text(it, color = TextDim, style = MaterialTheme.typography.bodySmall)
        }
        Slider(
            modifier = Modifier
                .reportsSliderTouch(LocalSliderTouch.current)
                .passesVerticalFocus(LocalFocusManager.current),
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            steps = steps,
            colors = settingSliderColors(),
        )
    }
}
