package com.joegec.joycon2android.tile

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import androidx.core.content.ContextCompat
import com.joegec.joycon2android.AppContainer
import com.joegec.joycon2android.JoyconApplication
import com.joegec.joycon2android.R
import com.joegec.joycon2android.ble.ScanBlocker
import com.joegec.joycon2android.service.Joycon2Service
import com.joegec.joycon2android.service.mainActivityIntent
import com.joegec.joycon2android.service.openAppIntent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class ScanTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var listening: Job? = null
    private val container: AppContainer get() = (application as JoyconApplication).container

    override fun onStartListening() {
        listening?.cancel()
        listening = scope.launch {
            combine(container.controllerRepository.scanning, container.scanReadiness.observe(), ::ScanTileState)
                .distinctUntilChanged()
                .collect(::show)
        }
    }

    override fun onStopListening() {
        listening?.cancel()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onClick() {
        when (currentState().tap()) {
            ScanTileTap.SCAN -> scan()
            ScanTileTap.STOP -> container.stopScan()
            ScanTileTap.OPEN_APP -> unlockAndRun(::openApp)
        }
    }

    private fun currentState() =
        ScanTileState(container.controllerRepository.scanning.value, container.scanReadiness.blocker())

    // Android 12+ throws if it doesn't count the tap as permission to start from the background.
    private fun scan() {
        try {
            ContextCompat.startForegroundService(this, Joycon2Service.scanIntent(this))
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Could not scan from the tile: ${e.message}")
            unlockAndRun(::openApp)
        }
    }

    private fun openApp() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(openAppIntent(this))
        } else {
            openAppBeforeAndroid14()
        }
    }

    @Suppress("DEPRECATION")
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openAppBeforeAndroid14() {
        startActivityAndCollapse(mainActivityIntent(this).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun show(state: ScanTileState) {
        val tile = qsTile ?: return
        val hint = state.hint()?.let(::getString)
        // A blocked tile stays tappable: the tap opens the app to fix it.
        tile.state = if (state.scanning) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.tile_scan)
        tile.contentDescription = listOfNotNull(tile.label, hint).joinToString()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) tile.subtitle = hint
        tile.updateTile()
    }

    private fun ScanTileState.hint(): Int? = when {
        scanning -> R.string.widget_status_scanning
        else -> when (blocker) {
            ScanBlocker.PERMISSION -> R.string.tile_needs_permission
            ScanBlocker.BLUETOOTH_OFF -> R.string.widget_status_bluetooth_off
            ScanBlocker.LOCATION_OFF -> R.string.tile_location_off
            null -> null
        }
    }

    private companion object {
        const val TAG = "ScanTileService"
    }
}
