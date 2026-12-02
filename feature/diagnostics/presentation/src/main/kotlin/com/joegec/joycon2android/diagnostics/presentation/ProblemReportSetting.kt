package com.joegec.joycon2android.diagnostics.presentation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.joegec.joycon2android.ui.theme.Dimens
import com.joegec.joycon2android.ui.theme.TextDim
import com.joegec.joycon2android.ui.theme.TextTitle

@Composable
fun ProblemReportSetting(
    state: ProblemReportState,
    onDownloadLogs: () -> Unit,
    onStorageDenied: () -> Unit,
    onOpenNewIssue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val downloadLogs = rememberStorageGuarded(state.needsStoragePermission, onDownloadLogs, onStorageDenied)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.featureCardTitleGap)) {
        Text(stringResource(R.string.problem_report_title), color = TextTitle, style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.problem_report_description), color = TextDim, style = MaterialTheme.typography.bodySmall)
        Row(
            Modifier.fillMaxWidth().padding(top = Dimens.elementSpacing),
            horizontalArrangement = Arrangement.spacedBy(Dimens.elementSpacing),
        ) {
            ReportButton(Icons.Filled.Download, R.string.problem_report_logs, !state.busy, downloadLogs, Modifier.weight(1f))
            ReportButton(
                Icons.AutoMirrored.Filled.OpenInNew,
                R.string.problem_report_github,
                enabled = true,
                onClick = onOpenNewIssue,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ReportButton(icon: ImageVector, @StringRes label: Int, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = modifier, shape = RoundedCornerShape(Dimens.buttonCorner)) {
        Icon(icon, contentDescription = null, tint = TextDim, modifier = Modifier.size(Dimens.iconSizeSmall))
        Text(stringResource(label), color = TextDim, modifier = Modifier.padding(start = Dimens.elementSpacing))
    }
}
