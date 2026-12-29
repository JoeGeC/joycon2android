package com.joegec.joycon2android.buttonmapping.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.joegec.joycon2android.buttonmapping.JoyconSide
import com.joegec.joycon2android.buttonmapping.MappingSource
import com.joegec.joycon2android.buttonmapping.SourceCapture
import com.joegec.joycon2android.buttonmapping.heldSources

/** Reports every one of [offeredIds] the player held, once they let go of them all. Device keys pause meanwhile. */
@Composable
internal fun CaptureHeldSources(
    controller: LiveController,
    side: JoyconSide,
    heldSideways: Boolean,
    offeredIds: Set<String>,
    pauseDeviceKeys: (Boolean) -> Unit,
    onCaptured: (Set<MappingSource>) -> Unit,
) {
    DisposableEffect(Unit) {
        pauseDeviceKeys(true)
        onDispose { pauseDeviceKeys(false) }
    }
    val inputs by controller.inputs.collectAsState()
    val held = controller.player.withLiveInput(inputs).heldSources(side, heldSideways).filterTo(mutableSetOf()) { it.id in offeredIds }
    var capture by remember { mutableStateOf(SourceCapture(before = held)) }
    val currentOnCaptured by rememberUpdatedState(onCaptured)
    LaunchedEffect(held) {
        capture = capture.next(held)
        if (capture.released) currentOnCaptured(capture.collected)
    }
}
