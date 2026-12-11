package com.joegec.joycon2android.buttonmapping.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.joegec.joycon2android.buttonmapping.PointerControl
import com.joegec.joycon2android.ui.components.SegmentedChoice
import com.joegec.joycon2android.ui.theme.Dimens
import com.joegec.joycon2android.ui.theme.Motion
import com.joegec.joycon2android.ui.theme.TextDim
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier

@Composable
internal fun PointerControlChoice(
    options: List<PointerControl>,
    selected: PointerControl,
    changed: Boolean,
    onSelect: (PointerControl) -> Unit,
) {
    Column(
        Modifier.padding(bottom = Dimens.mappingSwitchBottomPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.choiceDescriptionGap),
    ) {
        if (options.size > 1) SegmentedChoice(options.map { it to it.label() }, selected, onSelect)
        AnimatedContent(
            selected,
            transitionSpec = { fadeIn(Motion.easeOut()) togetherWith fadeOut(Motion.easeOut()) },
            label = "description",
        ) { control ->
            Text(control.description(), color = changedColor(changed, TextDim), style = MaterialTheme.typography.bodySmall)
        }
    }
}
