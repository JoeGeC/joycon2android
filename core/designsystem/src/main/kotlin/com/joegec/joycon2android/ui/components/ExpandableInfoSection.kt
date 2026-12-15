package com.joegec.joycon2android.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.joegec.joycon2android.core.designsystem.R
import com.joegec.joycon2android.ui.theme.Dimens
import com.joegec.joycon2android.ui.theme.TextDim
import com.joegec.joycon2android.ui.theme.TextTitle
import com.joegec.joycon2android.ui.theme.WarningText
import com.joegec.joycon2android.ui.theme.highlightShape

@Composable
fun ExpandableInfoSection(
    title: String,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
    insidePadding: Dp = Dimens.highlightPadding,
    onInfoClick: (() -> Unit)? = null,
    titleColor: Color = TextTitle,
    /** Flags a problem inside, so a collapsed section still shows it. */
    warning: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }

    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .highlightShape()
                .clickable { expanded = !expanded }
                .padding(horizontal = insidePadding, vertical = Dimens.elementSpacing),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimens.elementSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    color = titleColor,
                    style = MaterialTheme.typography.titleSmall,
                )
                if (warning) {
                    Icon(
                        Icons.Filled.WarningAmber,
                        contentDescription = stringResource(R.string.setting_warning),
                        tint = WarningText,
                        modifier = Modifier.size(Dimens.iconSizeSmall),
                    )
                }
                if (onInfoClick != null) {
                    Icon(
                        Icons.Outlined.Info,
                        contentDescription = stringResource(R.string.more_info),
                        tint = TextDim,
                        modifier = Modifier
                            .highlightShape()
                            .clickable(onClick = onInfoClick)
                            .padding(Dimens.iconHighlightPadding)
                            .size(Dimens.iconSizeSmall),
                    )
                }
            }
            Icon(
                if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = TextDim,
            )
        }
        AnimatedVisibility(
            visible = expanded,
            // docs/DESIGN.md#motion: grown open, a D-pad press can leave focus off-screen.
            enter = fadeIn(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(Modifier.padding(start = insidePadding, end = insidePadding, bottom = insidePadding), content = content)
        }
    }
}
