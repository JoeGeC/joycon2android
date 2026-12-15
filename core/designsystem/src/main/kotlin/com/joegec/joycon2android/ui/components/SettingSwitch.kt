package com.joegec.joycon2android.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.joegec.joycon2android.core.designsystem.R
import com.joegec.joycon2android.ui.theme.Accent
import com.joegec.joycon2android.ui.theme.Dimens
import com.joegec.joycon2android.ui.theme.TextDim
import com.joegec.joycon2android.ui.theme.TextTitle
import com.joegec.joycon2android.ui.theme.WarningText

@Composable
fun SettingSwitch(
    title: String,
    description: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    titleColor: Color = TextTitle,
    descriptionColor: Color = TextDim,
    titleStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    warning: String? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                interactionSource = null,
                indication = null,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = titleColor, style = titleStyle)
            description?.let {
                Spacer(Modifier.height(Dimens.featureCardTitleGap))
                Text(it, color = descriptionColor, style = MaterialTheme.typography.bodySmall)
            }
            warning?.let {
                Spacer(Modifier.height(Dimens.featureCardTitleGap))
                SettingWarning(it)
            }
        }
        Spacer(Modifier.width(Dimens.featureCardSwitchGap))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Accent),
        )
    }
}

/** With an [action], the whole warning is one full-width focusable button, its label styled as a link at the end. */
@Composable
fun SettingWarning(text: String, action: WarningAction? = null) {
    Row(
        modifier = if (action == null) Modifier else Modifier
            .fillMaxWidth()
            .highlightOutset(Dimens.highlightPadding, Dimens.highlightPadding)
            .clip(RoundedCornerShape(Dimens.buttonCorner))
            .clickable(role = Role.Button, onClickLabel = action.label, onClick = action.onClick)
            .padding(Dimens.highlightPadding),
        horizontalArrangement = Arrangement.spacedBy(Dimens.statusDotGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.WarningAmber,
            contentDescription = stringResource(R.string.setting_warning),
            tint = WarningText,
            modifier = Modifier.size(Dimens.iconSizeTiny),
        )
        Text(warningText(text, action), color = WarningText, style = MaterialTheme.typography.bodySmall)
    }
}

private fun warningText(text: String, action: WarningAction?): AnnotatedString = buildAnnotatedString {
    append(text)
    action ?: return@buildAnnotatedString
    append(" ")
    withStyle(SpanStyle(color = Accent, fontWeight = FontWeight.Bold)) { append(action.label) }
}
