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
import com.joegec.joycon2android.buttonmapping.Console
import com.joegec.joycon2android.buttonmapping.Grip
import com.joegec.joycon2android.buttonmapping.padFollowsGrip
import com.joegec.joycon2android.core.buttonmapping.presentation.R
import com.joegec.joycon2android.ui.components.SegmentedChoice
import com.joegec.joycon2android.ui.theme.Dimens
import com.joegec.joycon2android.ui.theme.Motion
import com.joegec.joycon2android.ui.theme.TextDim

/** docs/virtual-gamepad.md#grip */
@Composable
internal fun GripChoice(console: Console, selected: Grip, changed: Boolean, onSelect: (Grip) -> Unit) {
    Column(
        Modifier.padding(bottom = Dimens.mappingSwitchBottomPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.choiceDescriptionGap),
    ) {
        SegmentedChoice(Grip.entries.map { it to it.label() }, selected, onSelect)
        AnimatedContent(
            selected,
            transitionSpec = { fadeIn(Motion.easeOut()) togetherWith fadeOut(Motion.easeOut()) },
            label = "description",
        ) { grip ->
            Text(grip.description(console), color = changedColor(changed, TextDim), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Grip.label(): String = when (this) {
    Grip.SIDEWAYS -> stringResource(R.string.grip_sideways)
    Grip.UPRIGHT -> stringResource(R.string.grip_upright)
}

@Composable
private fun Grip.description(console: Console): String = when {
    !console.padFollowsGrip -> stringResource(R.string.grip_device_keys_description)
    this == Grip.SIDEWAYS -> stringResource(R.string.grip_sideways_description)
    else -> stringResource(R.string.grip_upright_description)
}
