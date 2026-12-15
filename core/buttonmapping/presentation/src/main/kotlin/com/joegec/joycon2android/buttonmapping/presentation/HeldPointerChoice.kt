package com.joegec.joycon2android.buttonmapping.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.joegec.joycon2android.buttonmapping.HeldPointer
import com.joegec.joycon2android.core.buttonmapping.presentation.R
import com.joegec.joycon2android.ui.components.SegmentedChoice
import com.joegec.joycon2android.ui.theme.Dimens
import com.joegec.joycon2android.ui.theme.Motion
import com.joegec.joycon2android.ui.theme.TextDim
import com.joegec.joycon2android.ui.theme.TextTitle

@Composable
internal fun HeldPointerChoice(
    options: List<HeldPointer>,
    selected: HeldPointer,
    changed: Boolean,
    onSelect: (HeldPointer) -> Unit,
) {
    Column(
        Modifier.padding(bottom = Dimens.mappingSwitchBottomPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.choiceDescriptionGap),
    ) {
        Text(stringResource(R.string.held_pointer_title), color = changedColor(changed, TextTitle), style = MaterialTheme.typography.bodyMedium)
        SegmentedChoice(options.map { it to it.label() }, selected, onSelect)
        AnimatedContent(
            selected,
            transitionSpec = { fadeIn(Motion.easeOut()) togetherWith fadeOut(Motion.easeOut()) },
            label = "description",
        ) { pointer ->
            Text(pointer.description(), color = changedColor(changed, TextDim), style = MaterialTheme.typography.bodySmall)
        }
    }
}
