package com.joegec.joycon2android.buttonmapping.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.joegec.joycon2android.buttonmapping.JoyconSide
import com.joegec.joycon2android.buttonmapping.MappingSource
import com.joegec.joycon2android.core.buttonmapping.presentation.R
import com.joegec.joycon2android.ui.theme.Accent
import com.joegec.joycon2android.ui.theme.CardBg
import com.joegec.joycon2android.ui.theme.TextDim
import com.joegec.joycon2android.ui.theme.TextTitle

/** Binds [targetLabel] to what the player presses next, several held together as one chord. */
@Composable
internal fun PressToMapDialog(
    targetLabel: String,
    controller: LiveController,
    side: JoyconSide,
    heldSideways: Boolean,
    offeredIds: Set<String>,
    pauseDeviceKeys: (Boolean) -> Unit,
    onPressed: (Set<MappingSource>) -> Unit,
    onChooseFromList: () -> Unit,
    onDismiss: () -> Unit,
) {
    CaptureHeldSources(controller, side, heldSideways, offeredIds, pauseDeviceKeys, onPressed)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBg,
        title = {
            Text(stringResource(R.string.press_to_map_title, targetLabel), color = TextTitle, style = MaterialTheme.typography.titleSmall)
        },
        text = {
            Text(stringResource(R.string.press_to_map_body), color = TextDim, style = MaterialTheme.typography.bodyMedium)
        },
        confirmButton = {
            TextButton(onClick = onChooseFromList) {
                Text(stringResource(R.string.press_to_map_choose), color = Accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.controller_mapping_cancel), color = TextDim)
            }
        },
    )
}
